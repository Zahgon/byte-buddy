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
package net.bytebuddy.build.gradle;

import groovy.lang.Closure;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.BuildLogger;
import net.bytebuddy.build.EntryPoint;
import net.bytebuddy.build.Plugin;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.dynamic.scaffold.inline.MethodNameTransformer;
import net.bytebuddy.utility.nullability.MaybeNull;
import net.bytebuddy.utility.nullability.UnknownNull;
import org.gradle.api.Action;
import org.gradle.api.DefaultTask;
import org.gradle.api.logging.Logger;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.Optional;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * An abstract Byte Buddy task implementation.
 */
public abstract class AbstractByteBuddyTask extends DefaultTask {

    /**
     * The transformations to apply.
     */
    private final List<Transformation> transformations;

    /**
     * The entry point to use.
     */
    @UnknownNull
    private EntryPoint entryPoint;

    /**
     * The suffix to use for rebased methods or the empty string if a random suffix should be used.
     */
    @UnknownNull
    private String suffix;

    /**
     * {@code true} if the transformation should fail if a live initializer is used.
     */
    private boolean failOnLiveInitializer;

    /**
     * {@code true} if a warning should be issued for an empty type set.
     */
    private boolean warnOnEmptyTypeSet;

    /**
     * {@code true} if the transformation should fail fast.
     */
    private boolean failFast;

    /**
     * {@code true} if extended parsing should be used.
     */
    private boolean extendedParsing;

    /**
     * Determines if the build should discover Byte Buddy build plugins on this Maven plugin's class loader.
     * Discovered plugins are stored by their name in the <i>/META-INF/net.bytebuddy/build.plugins</i> file
     * where each line contains the fully qualified class name. Discovered plugins are not provided with any
     * explicit constructor arguments.
     */
    @UnknownNull
    private Discovery discovery;

    /**
     * The number of threads to use for transforming or {@code 0} if the transformation should be applied in the main thread.
     */
    private int threads;

    /**
     * The class file version to use for creating auxiliary types or {@code null} if the
     * version is determined implicitly.
     */
    @MaybeNull
    private ClassFileVersion classFileVersion;

    /**
     * The class file version to use for resolving multi-release jar files or {@code null} if
     * {@link #classFileVersion} or the implicit version should be used.
     */
    @MaybeNull
    private ClassFileVersion multiReleaseClassFileVersion;

    /**
     * Creates a new abstract Byte Buddy task.
     */
    protected AbstractByteBuddyTask() {
        transformations = new ArrayList<Transformation>();
    }

    @Nested
    public List<Transformation> getTransformations() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void transformation(Closure<Transformation> closure) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void transformation(Action<Transformation> action) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Input
    public EntryPoint getEntryPoint() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setEntryPoint(EntryPoint entryPoint) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Input
    public String getSuffix() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setSuffix(String suffix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Internal
    public boolean isFailOnLiveInitializer() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setFailOnLiveInitializer(boolean failOnLiveInitializer) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Internal
    public boolean isWarnOnEmptyTypeSet() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setWarnOnEmptyTypeSet(boolean warnOnEmptyTypeSet) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Internal
    public boolean isFailFast() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setFailFast(boolean failFast) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Input
    public boolean isExtendedParsing() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setExtendedParsing(boolean extendedParsing) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Input
    public Discovery getDiscovery() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setDiscovery(Discovery discovery) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Internal
    public int getThreads() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setThreads(int threads) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    @Input
    @Optional
    public ClassFileVersion getClassFileVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setClassFileVersion(@MaybeNull ClassFileVersion classFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    @Input
    @Optional
    public ClassFileVersion getMultiReleaseClassFileVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setMultiReleaseClassFileVersion(@MaybeNull ClassFileVersion multiReleaseClassFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Returns the source file or folder.
     *
     * @return The source file or folder.
     */
    protected abstract File source();

    /**
     * Returns the target file or folder.
     *
     * @return The target file or folder.
     */
    protected abstract File target();

    /**
     * Returns the class path to supply to the plugin engine.
     *
     * @return The class path to supply to the plugin engine.
     */
    protected abstract Iterable<File> classPath();

    /**
     * Returns the discovery class path or {@code null} if not specified.
     *
     * @return The discovery class path or {@code null} if not specified.
     */
    @MaybeNull
    protected abstract Iterable<File> discoverySet();

    protected void doApply(Plugin.Engine.Source source, Plugin.Engine.Target target) throws IOException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static void apply(Logger logger, ClassLoader rootLoader, List<Transformation> transformations, Discovery discovery, ClassFileLocator rootLocator, Iterable<File> artifacts, @MaybeNull Iterable<File> discoverySet, EntryPoint entryPoint, ClassFileVersion classFileVersion, ClassFileVersion multiReleaseClassFileVersion, Plugin.Factory.UsingReflection.ArgumentResolver rootLocationResolver, String suffix, int threads, boolean extendedParsing, boolean failFast, boolean failOnLiveInitializer, boolean warnOnEmptyTypeSet, Plugin.Engine.Source source, Plugin.Engine.Target target) throws IOException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected static boolean deleteRecursively(Iterable<File> files) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected static boolean deleteRecursively(File file) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * A {@link net.bytebuddy.build.Plugin.Engine.Listener} that logs several relevant events during the build.
     */
    protected static class TransformationLogger extends Plugin.Engine.Listener.Adapter {

        /**
         * The logger to delegate to.
         */
        private final Logger logger;

        /**
         * Creates a new transformation logger.
         *
         * @param logger The logger to delegate to.
         */
        protected TransformationLogger(Logger logger) {
            this.logger = logger;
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
     * A class loader that resolves a source set while still loading Byte Buddy classes from the Gradle plugin.
     */
    protected static class ByteBuddySkippingUrlClassLoader extends URLClassLoader {

        /**
         * Creates a new class loader that skips Byte Buddy classes.
         *
         * @param parent The parent class loader.
         * @param url    The URLs of the source set.
         */
        protected ByteBuddySkippingUrlClassLoader(ClassLoader parent, URL[] url) {
            super(url, parent);
        }

        protected static ClassLoader of(ClassLoader classLoader, @MaybeNull Iterable<File> discoverySet) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
