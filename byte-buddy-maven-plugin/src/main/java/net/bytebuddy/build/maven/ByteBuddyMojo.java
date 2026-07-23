/*
 * Copyright 2014 - Present Rafael Winterhalter
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package net.bytebuddy.build.maven;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.BuildLogger;
import net.bytebuddy.build.EntryPoint;
import net.bytebuddy.build.Plugin;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.dynamic.scaffold.inline.MethodNameTransformer;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.utility.CompoundList;
import net.bytebuddy.utility.nullability.MaybeNull;
import net.bytebuddy.utility.nullability.UnknownNull;
import org.apache.maven.artifact.Artifact;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.model.Dependency;
import org.apache.maven.model.PluginManagement;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecution;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugin.logging.Log;
import org.apache.maven.plugins.annotations.Component;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.plugins.annotations.ResolutionScope;
import org.apache.maven.project.MavenProject;
import org.apache.maven.repository.internal.MavenRepositorySystemUtils;
import org.codehaus.plexus.util.Scanner;
import org.codehaus.plexus.util.xml.Xpp3Dom;
import org.eclipse.aether.RepositorySystem;
import org.eclipse.aether.RepositorySystemSession;
import org.eclipse.aether.collection.CollectRequest;
import org.eclipse.aether.collection.DependencyCollectionException;
import org.eclipse.aether.graph.DependencyNode;
import org.eclipse.aether.resolution.DependencyRequest;
import org.eclipse.aether.resolution.DependencyResolutionException;
import org.eclipse.aether.util.graph.visitor.PreorderNodeListGenerator;
import org.sonatype.plexus.build.incremental.BuildContext;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A Maven plugin for applying Byte Buddy transformations during a build.
 */
public abstract class ByteBuddyMojo extends AbstractMojo {

    /**
     * The file extension for Java source files.
     */
    private static final String JAVA_FILE_EXTENSION = ".java";

    /**
     * The Maven project.
     */
    @UnknownNull
    @Parameter(defaultValue = "${project}", readonly = true)
    public MavenProject project;

    /**
     * The current execution of this plugin.
     */
    @UnknownNull
    @Parameter(defaultValue = "${mojoExecution}", readonly = true)
    public MojoExecution execution;

    /**
     * The currently used repository system.
     */
    @UnknownNull
    @Component
    public RepositorySystem repositorySystem;

    /**
     * The currently used system session for the repository system.
     */
    @MaybeNull
    @Parameter(defaultValue = "${repositorySystemSession}", readonly = true)
    public RepositorySystemSession repositorySystemSession;

    /**
     * <p>
     * The list of transformations. A transformation <b>must</b> specify the {@code plugin} property, containing the name of a class to apply.
     * Additionally, it is possible to optionally specify Maven coordinates for a project that contains this plugin class as {@code groupId},
     * {@code artifactId} and {@code version}. If any of the latter properties is not set, this projects coordinate is used.
     * </p>
     * <p>
     * For example, the following configuration applies the {@code foo.Bar} class which must implement {@link Plugin} from artifact
     * {@code transform-artifact} with this project's group and version:
     * </p>
     * <blockquote><pre>{@code
     * <transformations>
     *   <transformation>
     *     <plugin>foo.Bar< /plugin>
     *     <artifactId>transform-artifact< /artifactId>
     *   < /transformation>
     * < /transformations>
     * }</pre></blockquote>
     * <p>
     * If the list of {@code transformations} is empty or is not supplied at all, this plugin does not apply but prints a warning.
     * </p>
     */
    @MaybeNull
    @Parameter
    public List<Transformation> transformations;

    /**
     * <p>
     * The initializer used for creating a {@link net.bytebuddy.ByteBuddy} instance and for applying a transformation. By default,
     * a type is rebased. The initializer's {@code entryPoint} property can be set to any constant name of {@link EntryPoint.Default}
     * or to a class name. If the latter applies, it is possible to set Maven coordinates for a Maven plugin which defines this
     * class where any property defaults to this project's coordinates.
     * </p>
     * <p>
     * For example, the following configuration applies the {@code foo.Qux} class which must implement {@link EntryPoint} from
     * artifact {@code initialization-artifact} with this project's group and version:
     * </p>
     * <blockquote><pre>{@code
     * <initialization>
     *   <entryPoint>foo.Qux< /entryPoint>
     *   <artifactId>initialization-artifact< /artifactId>
     * < /initialization>
     * }</pre></blockquote>
     */
    @MaybeNull
    @Parameter
    public Initialization initialization;

    /**
     * Specifies the method name suffix that is used when type's method need to be rebased. If this property is not
     * set or is empty, a random suffix will be appended to any rebased method. If this property is set, the supplied
     * value is appended to the original method name.
     */
    @MaybeNull
    @Parameter
    public String suffix;

    /**
     * When transforming classes during build time, it is not possible to apply any transformations which require a class
     * in its loaded state. Such transformations might imply setting a type's static field to a user interceptor or similar
     * transformations. If this property is set to {@code false}, this plugin does not throw an exception if such a live
     * initializer is defined during a transformation process.
     */
    @Parameter(defaultValue = "true", required = true)
    public boolean failOnLiveInitializer;

    /**
     * When set to {@code true}, this mojo is not applied to the current module.
     */
    @Parameter(defaultValue = "false", required = true)
    public boolean skip;

    /**
     * When set to {@code true}, this mojo warns of an non-existent output directory.
     */
    @Parameter(defaultValue = "true", required = true)
    public boolean warnOnMissingOutputDirectory;

    /**
     * When set to {@code true}, this mojo warns of not having transformed any types.
     */
    @Parameter(defaultValue = "true", required = true)
    public boolean warnOnEmptyTypeSet;

    /**
     * When set to {@code true}, this mojo fails immediately if a plugin cannot be applied.
     */
    @Parameter(defaultValue = "true", required = true)
    public boolean failFast;

    /**
     * When set to {@code true}, the debug information of class files should be parsed to extract parameter names.
     */
    @Parameter(defaultValue = "false", required = true)
    public boolean extendedParsing;

    /**
     * Determines if the build should discover Byte Buddy build plugins on this Maven plugin's class loader.
     * Discovered plugins are stored by their name in the <i>/META-INF/net.bytebuddy/build.plugins</i> file
     * where each line contains the fully qualified class name. Discovered plugins are not provided with any
     * explicit constructor arguments.
     */
    @MaybeNull
    @Parameter(defaultValue = "EMPTY", required = true)
    public Discovery discovery;

    /**
     * Scans the class path (or test class path) for Byte Buddy plugins to apply. This is not normally recommended as
     * it might cause a spurious application of plugins that are accidentally configured on the class path. It can
     * however serve as a convenience in projects with few dependencies where this allows for the use of Maven's
     * dependency version management.
     */
    @Parameter(defaultValue = "false", required = true)
    public boolean classPathDiscovery;

    /**
     * Indicates the amount of threads used for parallel type processing or {@code 0} for serial processing.
     */
    @Parameter(defaultValue = "0", required = true)
    public int threads;

    /**
     * Determines the tolerance of many milliseconds between this plugin run and the last edit are permitted
     * for considering a file as stale if the plugin was executed before. Can be set to {@code -1} to disable.
     */
    @Parameter(defaultValue = "0", required = true)
    public int staleMilliseconds;

    /**
     * Defines the version to use for resolving multi-release jar files. If not set, the Java compile version is used.
     */
    @MaybeNull
    @Parameter
    public Integer multiReleaseVersion;

    @SuppressFBWarnings(value = "DP_CREATE_CLASSLOADER_INSIDE_DO_PRIVILEGED", justification = "The security manager is not normally used within Maven.")
    public void execute() throws MojoExecutionException, MojoFailureException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Resolves the class path elements of the relevant output directory.
     *
     * @param coordinates Versions for managed dependencies.
     * @return The class path elements of the relevant output directory.
     * @throws MojoExecutionException If the user configuration results in an error.
     * @throws MojoFailureException   If the plugin application raises an error.
     */
    protected abstract List<String> resolveClassPathElements(Map<Coordinate, String> coordinates) throws MojoExecutionException, MojoFailureException;

    /**
     * Applies this mojo for the given setup.
     *
     * @param transformers The transformers to apply.
     * @param elements     The class path elements to consider.
     * @param coordinates  Versions for managed dependencies.
     * @throws MojoExecutionException If the plugin fails due to a user error.
     * @throws MojoFailureException   If the plugin fails due to an application error.
     * @throws IOException            If an I/O exception occurs.
     */
    protected abstract void apply(List<Transformer> transformers, List<String> elements, Map<Coordinate, String> coordinates) throws MojoExecutionException, MojoFailureException, IOException;

    @SuppressWarnings("unchecked")
    protected Plugin.Engine.Summary transform(List<? extends String> classPath, Map<Coordinate, String> coordinates, List<Transformer> transformers, Plugin.Engine.Source source, Plugin.Engine.Target target, File file, boolean filtered) throws MojoExecutionException, IOException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Makes a best effort of locating the configured Java version.
     *
     * @param project  The relevant Maven project.
     * @param property The targeted Maven property.
     * @return The Java version string of the configured build Java version or {@code null} if no explicit configuration was detected.
     */
    @MaybeNull
    private static String findJavaVersionString(MavenProject project, String property) {
        do {
            String value = project.getProperties().getProperty("maven.compiler." + property);
            if (value != null) {
                return value;
            }
            PluginManagement management = project.getPluginManagement();
            for (org.apache.maven.model.Plugin plugin : management == null ? project.getBuildPlugins() : CompoundList.of(project.getBuildPlugins(), management.getPlugins())) {
                if ("maven-compiler-plugin".equals(plugin.getArtifactId())) {
                    if (plugin.getConfiguration() instanceof Xpp3Dom) {
                        Xpp3Dom node = ((Xpp3Dom) plugin.getConfiguration()).getChild(property);
                        if (node != null) {
                            return node.getValue();
                        }
                    }
                }
            }
            project = project.getParent();
        } while (project != null);
        return null;
    }

    /**
     * Matches elements which represent a Java class that is represented in the list or an inner class of the classes represented in the list.
     */
    private static class FilePrefixMatcher extends ElementMatcher.Junction.ForNonNullValues<Plugin.Engine.Source.Element> {

        /**
         * A list of names to match.
         */
        private final List<String> names;

        /**
         * Create a new matcher for a list of names.
         *
         * @param names A list of included names.
         */
        private FilePrefixMatcher(List<String> names) {
            this.names = names;
        }

        protected boolean doMatch(Plugin.Engine.Source.Element target) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A version of the plugin that is bound to Maven's lifecycle.
     */
    public abstract static class ForLifecycleTypes extends ByteBuddyMojo {

        /**
         * The build context to support incremental builds.
         */
        @MaybeNull
        @Component
        public BuildContext context;

        /**
         * Determines if plugins are attempted to be built incrementally.
         */
        @Parameter(defaultValue = "false", required = true)
        public boolean incremental;

        /**
         * Returns the output directory to search for class files.
         *
         * @return The output directory to search for class files.
         */
        protected abstract String getOutputDirectory();

        /**
         * Returns the source directory that determines the class files to process.
         *
         * @return The source directory that serves as an input for the transformation.
         */
        @MaybeNull
        protected abstract String getSourceDirectory();

        @Override
        protected void apply(List<Transformer> transformers, List<String> elements, Map<Coordinate, String> coordinates) throws MojoExecutionException, IOException {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A Byte Buddy plugin that transforms a project's production class files.
         */
        public abstract static class ForProductionTypes extends ForLifecycleTypes {

            @Override
            protected String getOutputDirectory() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            @Override
            protected String getSourceDirectory() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A Byte Buddy plugin that transforms a project's production class files where runtime class
             * path elements are not included.
             */
            @Mojo(name = "transform", defaultPhase = LifecyclePhase.PROCESS_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.COMPILE)
            public static class WithoutRuntimeDependencies extends ForProductionTypes {

                @Override
                protected List<String> resolveClassPathElements(Map<Coordinate, String> coordinates) throws MojoFailureException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A Byte Buddy plugin that transforms a project's production class files where runtime class
             * path elements are included.
             */
            @Mojo(name = "transform-runtime", defaultPhase = LifecyclePhase.PROCESS_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.COMPILE_PLUS_RUNTIME)
            public static class WithRuntimeDependencies extends ForProductionTypes {

                @Override
                protected List<String> resolveClassPathElements(Map<Coordinate, String> coordinates) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A Byte Buddy plugin that transforms a project's production class files where all scopes but the test scope are included.
             */
            @Mojo(name = "transform-extended", defaultPhase = LifecyclePhase.PROCESS_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.COMPILE_PLUS_RUNTIME)
            public static class WithExtendedDependencies extends ForProductionTypes {

                @Override
                protected List<String> resolveClassPathElements(Map<Coordinate, String> coordinates) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A Byte Buddy plugin that transforms a project's test class files.
         */
        @Mojo(name = "transform-test", defaultPhase = LifecyclePhase.PROCESS_TEST_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.TEST)
        public static class ForTestTypes extends ForLifecycleTypes {

            @Override
            protected String getOutputDirectory() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            @Override
            protected String getSourceDirectory() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected List<String> resolveClassPathElements(Map<Coordinate, String> coordinates) throws MojoFailureException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * Transforms specified classes from files in a folder or a jar file to a folder or jar file.
     */
    @Mojo(name = "transform-location-empty", defaultPhase = LifecyclePhase.PROCESS_CLASSES, threadSafe = true)
    public static class ForExplicitLocations extends ByteBuddyMojo {

        /**
         * The source folder or jar file that should be transformed.
         */
        @UnknownNull
        @Parameter(required = true)
        public String source;

        /**
         * The target folder or jar file to where the transformed sources should be written to.
         */
        @UnknownNull
        @Parameter(required = true)
        public String target;

        /**
         * A list of dependencies to be included when resolving class files, additionally to the source jar.
         */
        @MaybeNull
        @Parameter
        public List<CoordinateConfiguration> dependencies;

        @Override
        protected List<String> resolveClassPathElements(Map<Coordinate, String> coordinates) throws MojoExecutionException, MojoFailureException {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected List<String> resolveImplicitClassPathElements() throws MojoFailureException {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        protected void apply(List<Transformer> transformers, List<String> elements, Map<Coordinate, String> coordinates) throws MojoExecutionException, MojoFailureException, IOException {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Transforms specified classes from files in a folder or a jar file to a folder or jar file. Additionally, all class path dependencies
         * will be made visible during plugin application.
         */
        @Mojo(name = "transform-location", defaultPhase = LifecyclePhase.PROCESS_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.COMPILE)
        public static class WithoutRuntimeDependencies extends ForExplicitLocations {

            @Override
            protected List<String> resolveImplicitClassPathElements() throws MojoFailureException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * Transforms specified classes from files in a folder or a jar file to a folder or jar file. Additionally, all class path dependencies
         * will be made visible during plugin application, including runtime dependencies.
         */
        @Mojo(name = "transform-location-runtime", defaultPhase = LifecyclePhase.PROCESS_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.COMPILE_PLUS_RUNTIME)
        public static class WithRuntimeDependencies extends ForExplicitLocations {

            @Override
            protected List<String> resolveImplicitClassPathElements() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * Transforms specified classes from files in a folder or a jar file to a folder or jar file. Additionally, all class path dependencies
         * will be made visible during plugin application, including any non-test dependencies.
         */
        @Mojo(name = "transform-location-extended", defaultPhase = LifecyclePhase.PROCESS_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.COMPILE_PLUS_RUNTIME)
        public static class WithExtendedDependencies extends ForExplicitLocations {

            @Override
            protected List<String> resolveImplicitClassPathElements() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * Transforms specified classes from files in a folder or a jar file to a folder or jar file. Additionally, all class path dependencies
         * will be made visible during plugin application, including any non-test and test dependencies.
         */
        @Mojo(name = "transform-location-test", defaultPhase = LifecyclePhase.PROCESS_TEST_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.TEST)
        public static class ForTestTypes extends ForExplicitLocations {

            @Override
            protected List<String> resolveImplicitClassPathElements() throws MojoFailureException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * Transforms all jars for a folder containing jar files, typically project dependencies.
     */
    @Mojo(name = "transform-dependencies", defaultPhase = LifecyclePhase.PROCESS_CLASSES, threadSafe = true, requiresDependencyResolution = ResolutionScope.COMPILE)
    public static class ForDependencyFolder extends ByteBuddyMojo {

        /**
         * The source folder that contains the project's dependencies.
         */
        @UnknownNull
        @Parameter(required = true)
        public String source;

        /**
         * The target folder that contains the project's dependencies or {@code null} if the {@link ForDependencyFolder#source} folder should be used.
         */
        @MaybeNull
        @Parameter(required = false)
        public String target;

        @Override
        protected List<String> resolveClassPathElements(Map<Coordinate, String> coordinates) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        protected void apply(List<Transformer> transformers, List<String> elements, Map<Coordinate, String> coordinates) throws MojoExecutionException, MojoFailureException, IOException {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A {@link BuildLogger} implementation for a Maven {@link Log}.
     */
    protected static class MavenBuildLogger implements BuildLogger {

        /**
         * The logger to delegate to.
         */
        private final Log log;

        /**
         * Creates a new Maven build logger.
         *
         * @param log The logger to delegate to.
         */
        protected MavenBuildLogger(Log log) {
            this.log = log;
        }

        public boolean isDebugEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void debug(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInfoEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void info(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isWarnEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void warn(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isErrorEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void error(String message, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A {@link Plugin.Engine.Listener} that logs several relevant events during the build.
     */
    protected static class TransformationLogger extends Plugin.Engine.Listener.Adapter {

        /**
         * The logger to delegate to.
         */
        private final Log log;

        /**
         * Creates a new transformation logger.
         *
         * @param log The logger to delegate to.
         */
        protected TransformationLogger(Log log) {
            this.log = log;
        }

        @Override
        public void onTransformation(TypeDescription typeDescription, List<Plugin> plugins) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public void onError(Map<TypeDescription, List<Throwable>> throwables) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public void onError(Plugin plugin, Throwable throwable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A transformer that is applied during the plugin's execution.
     */
    protected abstract static class Transformer {

        /**
         * Returns the name of the plugin to apply.
         *
         * @return The name of the plugin to apply.
         * @throws MojoExecutionException If the plugin name was not set.
         */
        protected abstract String getPlugin() throws MojoExecutionException;

        /**
         * Returns the argument resolvers to use.
         *
         * @return The argument resolvers to use.
         */
        protected abstract List<? extends Plugin.Factory.UsingReflection.ArgumentResolver> toArgumentResolvers();

        /**
         * Resolves the class loader to use for resolving the plugin.
         *
         * @param classLoaderResolver The class loader resolver to use.
         * @param coordinates         The managed coordinates of this project.
         * @param groupId             The group id of this project.
         * @param artifactId          The artifact id of this project.
         * @param version             The version of this project.
         * @param packaging           The packaging of this project.
         * @return The class loader to use.
         * @throws MojoFailureException   If the class loader resolution yields a failure.
         * @throws MojoExecutionException The class loader resolution is incorrect.
         */
        protected abstract ClassLoader toClassLoader(ClassLoaderResolver classLoaderResolver, Map<Coordinate, String> coordinates, String groupId, String artifactId, String version, String packaging) throws MojoFailureException, MojoExecutionException;

        /**
         * A transformer for an explicitly configured plugin.
         */
        protected static class ForConfiguredPlugin extends Transformer {

            /**
             * The configured transformation.
             */
            private final Transformation transformation;

            /**
             * Creates a new transformer for an explicitly configured plugin.
             *
             * @param transformation The configured transformation.
             */
            protected ForConfiguredPlugin(Transformation transformation) {
                this.transformation = transformation;
            }

            @Override
            protected String getPlugin() throws MojoExecutionException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected List<? extends Plugin.Factory.UsingReflection.ArgumentResolver> toArgumentResolvers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected ClassLoader toClassLoader(ClassLoaderResolver classLoaderResolver, Map<Coordinate, String> coordinates, String groupId, String artifactId, String version, String packaging) throws MojoFailureException, MojoExecutionException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A transformer for a discovered plugin.
         */
        protected static class ForDiscoveredPlugin extends Transformer {

            /**
             * The name of the discovered plugin.
             */
            private final String plugin;

            /**
             * Creates a new transformer for a discovered plugin.
             *
             * @param plugin The name of the discovered plugin.
             */
            protected ForDiscoveredPlugin(String plugin) {
                this.plugin = plugin;
            }

            @Override
            protected String getPlugin() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected List<? extends Plugin.Factory.UsingReflection.ArgumentResolver> toArgumentResolvers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected ClassLoader toClassLoader(ClassLoaderResolver classLoaderResolver, Map<Coordinate, String> coordinates, String groupId, String artifactId, String version, String packaging) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A transformer for a discovered plugin from the class path.
             */
            protected static class FromClassLoader extends ForDiscoveredPlugin {

                /**
                 * The class path elements for loading this plugin.
                 */
                private final List<String> classPath;

                /**
                 * Creates a new transformer for a discovered plugin from the class path.
                 *
                 * @param plugin    The name of the discovered plugin.
                 * @param classPath The class path elements for loading this plugin.
                 */
                protected FromClassLoader(String plugin, List<String> classPath) {
                    super(plugin);
                    this.classPath = classPath;
                }

                @Override
                @SuppressFBWarnings(value = "DP_CREATE_CLASSLOADER_INSIDE_DO_PRIVILEGED", justification = "The security manager is not normally used within Maven.")
                protected ClassLoader toClassLoader(ClassLoaderResolver classLoaderResolver, Map<Coordinate, String> coordinates, String groupId, String artifactId, String version, String packaging) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * A coordinate to locate a managed dependency.
     */
    protected static class Coordinate {

        /**
         * The managed dependency's group id.
         */
        private final String groupId;

        /**
         * The managed dependency's artifact id.
         */
        private final String artifactId;

        /**
         * Creates a new coordinate for a managed dependency.
         *
         * @param groupId    The managed depencency's group id.
         * @param artifactId The managed depencency's artifact id.
         */
        protected Coordinate(String groupId, String artifactId) {
            this.groupId = groupId;
            this.artifactId = artifactId;
        }

        @Override
        public int hashCode() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean equals(Object other) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A filter for files that were written before a given timestamp, to avoid duplicate application.
     */
    protected static class StalenessFilter extends ElementMatcher.Junction.ForNonNullValues<Plugin.Engine.Source.Element> {

        /**
         * The logger to use.
         */
        private final Log log;

        /**
         * The timestamp for files to be filtered if they were created before it.
         */
        private final long latestTimestamp;

        /**
         * A count of class files that were filtered.
         */
        private int filtered;

        /**
         * Creates a new staleness filter.
         *
         * @param log             The logger to use.
         * @param latestTimestamp The timestamp for files to be filtered if they were created before it.
         */
        protected StalenessFilter(Log log, long latestTimestamp) {
            this.log = log;
            this.latestTimestamp = latestTimestamp;
        }

        protected boolean doMatch(Plugin.Engine.Source.Element target) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected int getFiltered() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
