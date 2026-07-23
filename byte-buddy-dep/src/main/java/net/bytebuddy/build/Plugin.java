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
package net.bytebuddy.build;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.TypeResolutionStrategy;
import net.bytebuddy.dynamic.scaffold.inline.MethodNameTransformer;
import net.bytebuddy.implementation.LoadedTypeInitializer;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.pool.TypePool;
import net.bytebuddy.utility.CompoundList;
import net.bytebuddy.utility.FileSystem;
import net.bytebuddy.utility.QueueFactory;
import net.bytebuddy.utility.StreamDrainer;
import net.bytebuddy.utility.nullability.AlwaysNull;
import net.bytebuddy.utility.nullability.MaybeNull;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import static net.bytebuddy.matcher.ElementMatchers.none;

/**
 * <p>
 * A plugin that allows for the application of Byte Buddy transformations during a build process. This plugin's
 * transformation is applied to any type matching this plugin's type matcher. Plugin types must be public,
 * non-abstract and must declare a public default constructor to work.
 * </p>
 * <p>
 * A plugin is always used within the scope of a single plugin engine application and is disposed after closing. It might be used
 * concurrently and must assure its own thread-safety if run outside of a {@link Plugin.Engine} or when using a parallel
 * {@link Plugin.Engine.Dispatcher}.
 * </p>
 * <p>
 * For discoverability, plugin class names can be stored in a file named <i>META-INF/net.bytebuddy/build.plugins</i> with the fully
 * qualified class name of the plugin per line.
 * </p>
 */
public interface Plugin extends ElementMatcher<TypeDescription>, Closeable {

    /**
     * Applies this plugin.
     *
     * @param builder          The builder to use as a basis for the applied transformation.
     * @param typeDescription  The type being transformed.
     * @param classFileLocator A class file locator that can locate other types in the scope of the project.
     * @return The supplied builder with additional transformations registered.
     */
    DynamicType.Builder<?> apply(DynamicType.Builder<?> builder, TypeDescription typeDescription, ClassFileLocator classFileLocator);

    /**
     * <p>
     * A plugin that applies a preprocessor, i.e. causes a plugin engine's execution to defer all plugin applications until all types were discovered.
     * </p>
     * <p>
     * <b>Important</b>: The registration of a single plugin with preprocessor causes the deferral of all plugins' application that are registered
     * with a particular plugin engine. This will reduce parallel application if a corresponding {@link Engine.Dispatcher} is used and will increase
     * the engine application's memory consumption. Any alternative application of a plugin outside of a {@link Plugin.Engine} might not be capable
     * of preprocessing where the discovery callback is not invoked.
     * </p>
     */
    interface WithPreprocessor extends Plugin {

        /**
         * Invoked upon the discovery of a type that is not explicitly ignored.
         *
         * @param typeDescription  The discovered type.
         * @param classFileLocator A class file locator that can locate other types in the scope of the project.
         */
        void onPreprocess(TypeDescription typeDescription, ClassFileLocator classFileLocator);
    }

    /**
     * Allows for the generation of types before a plugin is applied.
     */
    interface WithInitialization extends Plugin {

        /**
         * Returns a mapping of classes that should be created before discovering any types.
         *
         * @param classFileLocator A class file locator that can locate other types in the scope of the project.
         * @return A mapping of types to their binary representation.
         */
        Map<TypeDescription, byte[]> initialize(ClassFileLocator classFileLocator);
    }

    /**
     * A factory for providing a build plugin.
     */
    interface Factory {

        /**
         * Returns a plugin that can be used for a transformation and which is subsequently closed.
         *
         * @return The plugin to use for type transformations.
         */
        Plugin make();

        /**
         * A simple factory that returns a preconstructed plugin instance.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Simple implements Factory {

            /**
             * The plugin to provide.
             */
            private final Plugin plugin;

            /**
             * Creates a simple plugin factory.
             *
             * @param plugin The plugin to provide.
             */
            public Simple(Plugin plugin) {
                this.plugin = plugin;
            }

            public Plugin make() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A plugin factory that uses reflection for instantiating a plugin.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class UsingReflection implements Factory {

            /**
             * The plugin type.
             */
            private final Class<? extends Plugin> type;

            /**
             * A list of argument providers that can be used for instantiating the plugin.
             */
            private final List<ArgumentResolver> argumentResolvers;

            /**
             * Creates a plugin factory that uses reflection for creating a plugin.
             *
             * @param type The plugin type.
             */
            public UsingReflection(Class<? extends Plugin> type) {
                this(type, Collections.<ArgumentResolver>emptyList());
            }

            /**
             * Creates a plugin factory that uses reflection for creating a plugin.
             *
             * @param type              The plugin type.
             * @param argumentResolvers A list of argument providers that can be used for instantiating the plugin.
             */
            protected UsingReflection(Class<? extends Plugin> type, List<ArgumentResolver> argumentResolvers) {
                this.type = type;
                this.argumentResolvers = argumentResolvers;
            }

            public UsingReflection with(ArgumentResolver... argumentResolver) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public UsingReflection with(List<? extends ArgumentResolver> argumentResolvers) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @SuppressWarnings("unchecked")
            public Plugin make() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An instantiator is responsible for invoking a plugin constructor reflectively.
             */
            protected interface Instantiator {

                /**
                 * Returns either this instantiator or the supplied instantiator, depending on the instances' states.
                 *
                 * @param instantiator The alternative instantiator.
                 * @return The dominant instantiator.
                 */
                Instantiator replaceBy(Resolved instantiator);

                /**
                 * Instantiates the represented plugin.
                 *
                 * @return The instantiated plugin.
                 */
                Plugin instantiate();

                /**
                 * An instantiator that is not resolved for creating an instance.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class Unresolved implements Instantiator {

                    /**
                     * The type for which no constructor was yet resolved.
                     */
                    private final Class<? extends Plugin> type;

                    /**
                     * Creates a new unresolved constructor.
                     *
                     * @param type The type for which no constructor was yet resolved.
                     */
                    protected Unresolved(Class<? extends Plugin> type) {
                        this.type = type;
                    }

                    public Instantiator replaceBy(Resolved instantiator) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Plugin instantiate() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * Represents an ambiguously resolved instantiator.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class Ambiguous implements Instantiator {

                    /**
                     * The left constructor.
                     */
                    private final Constructor<?> left;

                    /**
                     * The right constructor.
                     */
                    private final Constructor<?> right;

                    /**
                     * The resolved priority.
                     */
                    private final int priority;

                    /**
                     * The resolved number of parameters.
                     */
                    private final int parameters;

                    /**
                     * Creates a new ambiguous instantiator.
                     *
                     * @param left       The left constructor.
                     * @param right      The right constructor.
                     * @param priority   The resolved priority.
                     * @param parameters The resolved number of parameters.
                     */
                    protected Ambiguous(Constructor<?> left, Constructor<?> right, int priority, int parameters) {
                        this.left = left;
                        this.right = right;
                        this.priority = priority;
                        this.parameters = parameters;
                    }

                    public Instantiator replaceBy(Resolved instantiator) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Plugin instantiate() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * An instantiator that is resolved for a given constructor with arguments.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class Resolved implements Instantiator {

                    /**
                     * The represented constructor.
                     */
                    private final Constructor<? extends Plugin> constructor;

                    /**
                     * The constructor arguments.
                     */
                    private final List<?> arguments;

                    /**
                     * Creates a new resolved constructor.
                     *
                     * @param constructor The represented constructor.
                     * @param arguments   The constructor arguments.
                     */
                    protected Resolved(Constructor<? extends Plugin> constructor, List<?> arguments) {
                        this.constructor = constructor;
                        this.arguments = arguments;
                    }

                    protected Constructor<? extends Plugin> getConstructor() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Instantiator replaceBy(Resolved instantiator) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Plugin instantiate() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * Indicates that a constructor should be treated with a given priority if several constructors can be resolved.
             */
            @Documented
            @Target(ElementType.CONSTRUCTOR)
            @Retention(RetentionPolicy.RUNTIME)
            public @interface Priority {

                /**
                 * The default priority that is assumed for non-annotated constructors.
                 */
                int DEFAULT = 0;

                /**
                 * Indicates the priority of the annotated constructor.
                 *
                 * @return The priority of the annotated constructor.
                 */
                int value();
            }

            /**
             * Allows to resolve arguments for a {@link Plugin} constructor.
             */
            public interface ArgumentResolver {

                /**
                 * Attempts the resolution of an argument for a given parameter.
                 *
                 * @param index The parameter's index.
                 * @param type  The parameter's type.
                 * @return The resolution for the parameter.
                 */
                Resolution resolve(int index, Class<?> type);

                /**
                 * A resolution provided by an argument provider.
                 */
                interface Resolution {

                    /**
                     * Returns {@code true} if the represented argument is resolved successfully.
                     *
                     * @return {@code true} if the represented argument is resolved successfully.
                     */
                    boolean isResolved();

                    /**
                     * Returns the resolved argument if the resolution was successful.
                     *
                     * @return The resolved argument if the resolution was successful.
                     */
                    @MaybeNull
                    Object getArgument();

                    /**
                     * Represents an unresolved argument resolution.
                     */
                    enum Unresolved implements Resolution {

                        /**
                         * The singleton instance.
                         */
                        INSTANCE;

                        public boolean isResolved() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Object getArgument() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * Represents a resolved argument resolution.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    class Resolved implements Resolution {

                        /**
                         * The resolved argument which might be {@code null}.
                         */
                        @MaybeNull
                        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                        private final Object argument;

                        /**
                         * Creates a resolved argument resolution.
                         *
                         * @param argument The resolved argument which might be {@code null}.
                         */
                        public Resolved(@MaybeNull Object argument) {
                            this.argument = argument;
                        }

                        public boolean isResolved() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        @MaybeNull
                        public Object getArgument() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * An argument resolver that never resolves an argument.
                 */
                enum NoOp implements ArgumentResolver {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public Resolution resolve(int index, Class<?> type) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * An argument resolver that resolves parameters for a given type.
                 *
                 * @param <T> The type being resolved.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForType<T> implements ArgumentResolver {

                    /**
                     * The type being resolved.
                     */
                    private final Class<? extends T> type;

                    /**
                     * The instance to resolve for the represented type.
                     */
                    private final T value;

                    /**
                     * Creates a new argument resolver for a given type.
                     *
                     * @param type  The type being resolved.
                     * @param value The instance to resolve for the represented type.
                     */
                    protected ForType(Class<? extends T> type, T value) {
                        this.type = type;
                        this.value = value;
                    }

                    public static <S> ArgumentResolver of(Class<? extends S> type, S value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Resolution resolve(int index, Class<?> type) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * An argument resolver that resolves an argument for a specific parameter index.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForIndex implements ArgumentResolver {

                    /**
                     * A mapping of primitive types to their wrapper types.
                     */
                    private static final Map<Class<?>, Class<?>> WRAPPER_TYPES;

                    /*
                     * Creates the primitive to wrapper type mapping.
                     */
                    static {
                        WRAPPER_TYPES = new HashMap<Class<?>, Class<?>>();
                        WRAPPER_TYPES.put(boolean.class, Boolean.class);
                        WRAPPER_TYPES.put(byte.class, Byte.class);
                        WRAPPER_TYPES.put(short.class, Short.class);
                        WRAPPER_TYPES.put(char.class, Character.class);
                        WRAPPER_TYPES.put(int.class, Integer.class);
                        WRAPPER_TYPES.put(long.class, Long.class);
                        WRAPPER_TYPES.put(float.class, Float.class);
                        WRAPPER_TYPES.put(double.class, Double.class);
                    }

                    /**
                     * The index of the parameter to resolve.
                     */
                    private final int index;

                    /**
                     * The value to resolve for the represented index.
                     */
                    @MaybeNull
                    @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                    private final Object value;

                    /**
                     * Creates an argument resolver for a given index.
                     *
                     * @param index The index of the parameter to resolve.
                     * @param value The value to resolve for the represented index.
                     */
                    public ForIndex(int index, @MaybeNull Object value) {
                        this.index = index;
                        this.value = value;
                    }

                    public Resolution resolve(int index, Class<?> type) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * An argument resolver that resolves an argument for a specific parameter index by attempting a conversion via
                     * invoking a static {@code valueOf} method on the target type, if it exists. As an exception, the {@code char}
                     * and {@link Character} types are resolved if the string value represents a single character.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    public static class WithDynamicType implements ArgumentResolver {

                        /**
                         * The index of the parameter to resolve.
                         */
                        private final int index;

                        /**
                         * A string representation of the supplied value.
                         */
                        @MaybeNull
                        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                        private final String value;

                        /**
                         * Creates an argument resolver for a specific parameter index and attempts a dynamic resolution.
                         *
                         * @param index The index of the parameter to resolve.
                         * @param value A string representation of the supplied value.
                         */
                        public WithDynamicType(int index, @MaybeNull String value) {
                            this.index = index;
                            this.value = value;
                        }

                        public Resolution resolve(int index, Class<?> type) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }
        }
    }

    /**
     * A plugin engine allows the application of one or more plugins on class files found at a {@link Source} which are
     * then transferred and consumed by a {@link Target}.
     */
    interface Engine {

        /**
         * The name of the file that contains declares Byte Buddy plugins for discovery.
         */
        String PLUGIN_FILE = "META-INF/net.bytebuddy/build.plugins";

        /**
         * Defines a new Byte Buddy instance for usage for type creation.
         *
         * @param byteBuddy The Byte Buddy instance to use.
         * @return A new plugin engine that is equal to this engine but uses the supplied Byte Buddy instance.
         */
        Engine with(ByteBuddy byteBuddy);

        /**
         * Defines a new type strategy which determines the transformation mode for any instrumented type.
         *
         * @param typeStrategy The type strategy to use.
         * @return A new plugin engine that is equal to this engine but uses the supplied type strategy.
         */
        Engine with(TypeStrategy typeStrategy);

        /**
         * Defines a new pool strategy that determines how types are being described.
         *
         * @param poolStrategy The pool strategy to use.
         * @return A new plugin engine that is equal to this engine but uses the supplied pool strategy.
         */
        Engine with(PoolStrategy poolStrategy);

        /**
         * Appends the supplied class file locator to be queried for class files additionally to any previously registered
         * class file locators.
         *
         * @param classFileLocator The class file locator to append.
         * @return A new plugin engine that is equal to this engine but with the supplied class file locator being appended.
         */
        Engine with(ClassFileLocator classFileLocator);

        /**
         * Uses the supplied {@link ClassFileVersion} as a base for resolving multi-release jars, or {@code null}
         * if multi-release jars should not be resolved but be treated as regular jar files. This property might
         * not be applied if the underlying location mechanism does not supply manual resource resolution. Note that
         * classes that are of newer class file versions than the specified version are not resolved and simply copied.
         *
         * @param classFileVersion The class file version to use or {@code null} if multi-release jars should be ignored.
         * @return A new plugin engine that is equal to this engine but with the supplied class file version being used.
         */
        Engine with(@MaybeNull ClassFileVersion classFileVersion);

        /**
         * Appends the supplied listener to this engine.
         *
         * @param listener The listener to append.
         * @return A new plugin engine that is equal to this engine but with the supplied listener being appended.
         */
        Engine with(Listener listener);

        /**
         * Replaces the error handlers of this plugin engine without applying any error handlers.
         *
         * @return A new plugin engine that is equal to this engine but without any error handlers being registered.
         */
        Engine withoutErrorHandlers();

        /**
         * Replaces the error handlers of this plugin engine with the supplied error handlers.
         *
         * @param errorHandler The error handlers to apply.
         * @return A new plugin engine that is equal to this engine but with only the supplied error handlers being applied.
         */
        Engine withErrorHandlers(ErrorHandler... errorHandler);

        /**
         * Replaces the error handlers of this plugin engine with the supplied error handlers.
         *
         * @param errorHandlers The error handlers to apply.
         * @return A new plugin engine that is equal to this engine but with only the supplied error handlers being applied.
         */
        Engine withErrorHandlers(List<? extends ErrorHandler> errorHandlers);

        /**
         * Replaces the dispatcher factory of this plugin engine with a parallel dispatcher factory that uses the given amount of threads.
         *
         * @param threads The amount of threads to use.
         * @return A new plugin engine that is equal to this engine but with a parallel dispatcher factory using the specified amount of threads.
         */
        Engine withParallelTransformation(int threads);

        /**
         * Replaces the dispatcher factory of this plugin engine with the supplied dispatcher factory.
         *
         * @param dispatcherFactory The dispatcher factory to use.
         * @return A new plugin engine that is equal to this engine but with the supplied dispatcher factory being used.
         */
        Engine with(Dispatcher.Factory dispatcherFactory);

        /**
         * Ignores all types that are matched by this matcher or any previously registered ignore matcher.
         *
         * @param matcher The ignore matcher to append.
         * @return A new plugin engine that is equal to this engine but which ignores any type that is matched by the supplied matcher.
         */
        Engine ignore(ElementMatcher<? super TypeDescription> matcher);

        /**
         * Applies this plugin engine onto a given source and target.
         *
         * @param source  The source which is treated as a folder or a jar file, if a folder does not exist.
         * @param target  The target which is treated as a folder or a jar file, if a folder does not exist.
         * @param factory A list of plugin factories to a apply.
         * @return A summary of the applied transformation.
         * @throws IOException If an I/O error occurs.
         */
        Summary apply(File source, File target, Plugin.Factory... factory) throws IOException;

        /**
         * Applies this plugin engine onto a given source and target.
         *
         * @param source    The source which is treated as a folder or a jar file, if a folder does not exist.
         * @param target    The target which is treated as a folder or a jar file, if a folder does not exist.
         * @param factories A list of plugin factories to a apply.
         * @return A summary of the applied transformation.
         * @throws IOException If an I/O error occurs.
         */
        Summary apply(File source, File target, List<? extends Plugin.Factory> factories) throws IOException;

        /**
         * Applies this plugin engine onto a given source and target.
         *
         * @param source  The source to use.
         * @param target  The target to use.
         * @param factory A list of plugin factories to a apply.
         * @return A summary of the applied transformation.
         * @throws IOException If an I/O error occurs.
         */
        Summary apply(Source source, Target target, Plugin.Factory... factory) throws IOException;

        /**
         * Applies this plugin engine onto a given source and target.
         *
         * @param source    The source to use.
         * @param target    The target to use.
         * @param factories A list of plugin factories to a apply.
         * @return A summary of the applied transformation.
         * @throws IOException If an I/O error occurs.
         */
        Summary apply(Source source, Target target, List<? extends Plugin.Factory> factories) throws IOException;

        /**
         * A type strategy determines the transformation that is applied to a type description.
         */
        interface TypeStrategy {

            /**
             * Creates a builder for a given type.
             *
             * @param byteBuddy        The Byte Buddy instance to use.
             * @param typeDescription  The type being transformed.
             * @param classFileLocator A class file locator for finding the type's class file.
             * @return A dynamic type builder for the provided type.
             */
            DynamicType.Builder<?> builder(ByteBuddy byteBuddy, TypeDescription typeDescription, ClassFileLocator classFileLocator);

            /**
             * Default implementations for type strategies.
             */
            enum Default implements TypeStrategy {

                /**
                 * A type strategy that redefines a type's methods.
                 */
                REDEFINE {

                    public DynamicType.Builder<?> builder(ByteBuddy byteBuddy, TypeDescription typeDescription, ClassFileLocator classFileLocator) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A type strategy that rebases a type's methods.
                 */
                REBASE {

                    public DynamicType.Builder<?> builder(ByteBuddy byteBuddy, TypeDescription typeDescription, ClassFileLocator classFileLocator) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A type strategy that decorates a type.
                 */
                DECORATE {

                    public DynamicType.Builder<?> builder(ByteBuddy byteBuddy, TypeDescription typeDescription, ClassFileLocator classFileLocator) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

            }

            /**
             * A type strategy that represents a given {@link EntryPoint} for a build tool.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForEntryPoint implements TypeStrategy {

                /**
                 * The represented entry point.
                 */
                private final EntryPoint entryPoint;

                /**
                 * A method name transformer to use for rebasements.
                 */
                private final MethodNameTransformer methodNameTransformer;

                /**
                 * Creates a new type stratrgy for an entry point.
                 *
                 * @param entryPoint            The represented entry point.
                 * @param methodNameTransformer A method name transformer to use for rebasements.
                 */
                public ForEntryPoint(EntryPoint entryPoint, MethodNameTransformer methodNameTransformer) {
                    this.entryPoint = entryPoint;
                    this.methodNameTransformer = methodNameTransformer;
                }

                public DynamicType.Builder<?> builder(ByteBuddy byteBuddy, TypeDescription typeDescription, ClassFileLocator classFileLocator) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A pool strategy determines the creation of a {@link TypePool} for a plugin engine application.
         */
        interface PoolStrategy {

            /**
             * Creates a type pool.
             *
             * @param classFileLocator The class file locator to use.
             * @return An approptiate type pool.
             */
            TypePool typePool(ClassFileLocator classFileLocator);

            /**
             * A default implementation of a pool strategy where type descriptions are resolved lazily.
             */
            enum Default implements PoolStrategy {

                /**
                 * Enables faster class file parsing that does not process debug information of a class file.
                 */
                FAST(TypePool.Default.ReaderMode.FAST),
                /**
                 * Enables extended class file parsing that extracts parameter names from debug information, if available.
                 */
                EXTENDED(TypePool.Default.ReaderMode.EXTENDED);

                /**
                 * This strategy's reader mode.
                 */
                private final TypePool.Default.ReaderMode readerMode;

                /**
                 * Creates a default pool strategy.
                 *
                 * @param readerMode This strategy's reader mode.
                 */
                Default(TypePool.Default.ReaderMode readerMode) {
                    this.readerMode = readerMode;
                }

                public TypePool typePool(ClassFileLocator classFileLocator) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A pool strategy that resolves type descriptions eagerly. This can avoid additional overhead if the
             * majority of types is assumed to be resolved eventually.
             */
            enum Eager implements PoolStrategy {

                /**
                 * Enables faster class file parsing that does not process debug information of a class file.
                 */
                FAST(TypePool.Default.ReaderMode.FAST),
                /**
                 * Enables extended class file parsing that extracts parameter names from debug information, if available.
                 */
                EXTENDED(TypePool.Default.ReaderMode.EXTENDED);

                /**
                 * This strategy's reader mode.
                 */
                private final TypePool.Default.ReaderMode readerMode;

                /**
                 * Creates an eager pool strategy.
                 *
                 * @param readerMode This strategy's reader mode.
                 */
                Eager(TypePool.Default.ReaderMode readerMode) {
                    this.readerMode = readerMode;
                }

                public TypePool typePool(ClassFileLocator classFileLocator) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * An error handler that is used during a plugin engine application.
         */
        interface ErrorHandler {

            /**
             * Invoked if an error occured during a plugin's application on a given type.
             *
             * @param typeDescription The type being matched or transformed.
             * @param plugin          The plugin being applied.
             * @param throwable       The throwable that caused the error.
             */
            void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable);

            /**
             * Invoked after the application of all plugins was attempted if at least one error occured during handling a given type.
             *
             * @param typeDescription The type being transformed.
             * @param throwables      The throwables that caused errors during the application.
             */
            void onError(TypeDescription typeDescription, List<Throwable> throwables);

            /**
             * Invoked at the end of the build if at least one type transformation failed.
             *
             * @param throwables A mapping of types that failed during transformation to the errors that were caught.
             */
            void onError(Map<TypeDescription, List<Throwable>> throwables);

            /**
             * Invoked at the end of the build if a plugin could not be closed.
             *
             * @param plugin    The plugin that could not be closed.
             * @param throwable The error that was caused when the plugin was attempted to be closed.
             */
            void onError(Plugin plugin, Throwable throwable);

            /**
             * Invoked if a type transformation implied a live initializer.
             *
             * @param typeDescription The type that was transformed.
             * @param definingType    The type that implies the initializer which might be the type itself or an auxiliary type.
             */
            void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType);

            /**
             * Invoked if a type could not be resolved.
             *
             * @param typeName The name of the unresolved type.
             */
            void onUnresolved(String typeName);

            /**
             * Invoked when a manifest was found or found missing.
             *
             * @param manifest The located manifest or {@code null} if no manifest was found.
             */
            void onManifest(@MaybeNull Manifest manifest);

            /**
             * Invoked if a resource that is not a class file is discovered.
             *
             * @param name The name of the discovered resource.
             */
            void onResource(String name);

            /**
             * An implementation of an error handler that fails the plugin engine application.
             */
            enum Failing implements ErrorHandler {

                /**
                 * An error handler that fails the build immediatly on the first error.
                 */
                FAIL_FAST {

                    public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onError(Map<TypeDescription, List<Throwable>> throwables) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * An error handler that fails the build after applying all plugins if at least one plugin failed.
                 */
                FAIL_AFTER_TYPE {

                    public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onError(Map<TypeDescription, List<Throwable>> throwables) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * An error handler that fails the build after transforming all types if at least one plugin failed.
                 */
                FAIL_LAST {

                    public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onError(Map<TypeDescription, List<Throwable>> throwables) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ;

                public void onError(Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onUnresolved(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onManifest(Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onResource(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An error handler that enforces certain properties of the transformation.
             */
            enum Enforcing implements ErrorHandler {

                /**
                 * Enforces that all types could be resolved.
                 */
                ALL_TYPES_RESOLVED {

                    @Override
                    public void onUnresolved(String typeName) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * Enforces that no type has a live initializer.
                 */
                NO_LIVE_INITIALIZERS {

                    @Override
                    public void onLiveInitializer(TypeDescription typeDescription, TypeDescription initializedType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * Enforces that a source only produces class files.
                 */
                CLASS_FILES_ONLY {

                    @Override
                    public void onResource(String name) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * Enforces that a manifest is written to a target.
                 */
                MANIFEST_REQUIRED {

                    @Override
                    public void onManifest(@MaybeNull Manifest manifest) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ;

                public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Map<TypeDescription, List<Throwable>> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onUnresolved(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onManifest(@MaybeNull Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onResource(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A compound error handler.
             */
            class Compound implements ErrorHandler {

                /**
                 * The error handlers that are represented by this instance.
                 */
                private final List<ErrorHandler> errorHandlers;

                /**
                 * Creates a new compound error handler.
                 *
                 * @param errorHandler The error handlers that are represented by this instance.
                 */
                public Compound(ErrorHandler... errorHandler) {
                    this(Arrays.asList(errorHandler));
                }

                /**
                 * Creates a new compound error handler.
                 *
                 * @param errorHandlers The error handlers that are represented by this instance.
                 */
                public Compound(List<? extends ErrorHandler> errorHandlers) {
                    this.errorHandlers = new ArrayList<ErrorHandler>();
                    for (ErrorHandler errorHandler : errorHandlers) {
                        if (errorHandler instanceof Compound) {
                            this.errorHandlers.addAll(((Compound) errorHandler).errorHandlers);
                        } else if (!(errorHandler instanceof Listener.NoOp)) {
                            this.errorHandlers.add(errorHandler);
                        }
                    }
                }

                public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Map<TypeDescription, List<Throwable>> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onUnresolved(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onManifest(@MaybeNull Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onResource(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A listener that is invoked upon any event during a plugin engine application.
         */
        interface Listener extends ErrorHandler {

            /**
             * Invoked upon discovering a type but prior to its resolution.
             *
             * @param typeName The name of the discovered type.
             */
            void onDiscovery(String typeName);

            /**
             * Invoked after a type was transformed using a specific plugin.
             *
             * @param typeDescription The type being transformed.
             * @param plugin          The plugin that was applied.
             */
            void onTransformation(TypeDescription typeDescription, Plugin plugin);

            /**
             * Invoked after a type was transformed using at least one plugin.
             *
             * @param typeDescription The type being transformed.
             * @param plugins         A list of plugins that were applied.
             */
            void onTransformation(TypeDescription typeDescription, List<Plugin> plugins);

            /**
             * Invoked if a type description is ignored by a given plugin. This callback is not invoked,
             * if the ignore type matcher excluded a type from transformation.
             *
             * @param typeDescription The type being transformed.
             * @param plugin          The plugin that ignored the given type.
             */
            void onIgnored(TypeDescription typeDescription, Plugin plugin);

            /**
             * Invoked if one or more plugins did not transform a type. This callback is also invoked if an
             * ignore matcher excluded a type from transformation.
             *
             * @param typeDescription The type being transformed.
             * @param plugins         the plugins that ignored the type.
             */
            void onIgnored(TypeDescription typeDescription, List<Plugin> plugins);

            /**
             * Invoked upon completing handling a type that was either transformed or ignored.
             *
             * @param typeDescription The type that was transformed.
             */
            void onComplete(TypeDescription typeDescription);

            /**
             * A non-operational listener.
             */
            enum NoOp implements Listener {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public void onDiscovery(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onTransformation(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onTransformation(TypeDescription typeDescription, List<Plugin> plugins) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onIgnored(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onIgnored(TypeDescription typeDescription, List<Plugin> plugins) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Map<TypeDescription, List<Throwable>> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(TypeDescription typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onUnresolved(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onManifest(@MaybeNull Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onResource(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An adapter that implements all methods non-operational.
             */
            abstract class Adapter implements Listener {

                public void onDiscovery(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onTransformation(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onTransformation(TypeDescription typeDescription, List<Plugin> plugins) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onIgnored(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onIgnored(TypeDescription typeDescription, List<Plugin> plugins) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Map<TypeDescription, List<Throwable>> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(TypeDescription typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onUnresolved(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onManifest(@MaybeNull Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onResource(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A listener that forwards significant events of a plugin engine application to a {@link PrintStream}.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class StreamWriting extends Adapter {

                /**
                 * The prefix that is appended to all written messages.
                 */
                protected static final String PREFIX = "[Byte Buddy]";

                /**
                 * The print stream to delegate to.
                 */
                private final PrintStream printStream;

                /**
                 * Creates a new stream writing listener.
                 *
                 * @param printStream The print stream to delegate to.
                 */
                public StreamWriting(PrintStream printStream) {
                    this.printStream = printStream;
                }

                public static StreamWriting toSystemOut() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static StreamWriting toSystemError() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Listener withTransformationsOnly() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Listener withErrorsOnly() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onDiscovery(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onTransformation(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onIgnored(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onUnresolved(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(TypeDescription typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onManifest(@MaybeNull Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onResource(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A decorator for another listener to only print transformation and error events.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class WithTransformationsOnly extends Adapter {

                /**
                 * The delegate to forward events to.
                 */
                private final Listener delegate;

                /**
                 * Creates a new listener decorator that filter any event that is not related to transformation or errors.
                 *
                 * @param delegate The delegate to forward events to.
                 */
                public WithTransformationsOnly(Listener delegate) {
                    this.delegate = delegate;
                }

                @Override
                public void onTransformation(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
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
                public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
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
            }

            /**
             * A decorator for another listener to only print error events.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class WithErrorsOnly extends Adapter {

                /**
                 * The delegate to forward events to.
                 */
                private final Listener delegate;

                /**
                 * Creates a new listener decorator that filter any event that is not related to errors.
                 *
                 * @param delegate The delegate to forward events to.
                 */
                public WithErrorsOnly(Listener delegate) {
                    this.delegate = delegate;
                }

                @Override
                public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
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
            }

            /**
             * A listener decorator that forwards events to an error handler if they are applicable.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForErrorHandler extends Adapter {

                /**
                 * The error handler to delegate to.
                 */
                private final ErrorHandler errorHandler;

                /**
                 * Creates a new listener representation for an error handler.
                 *
                 * @param errorHandler The error handler to delegate to.
                 */
                public ForErrorHandler(ErrorHandler errorHandler) {
                    this.errorHandler = errorHandler;
                }

                @Override
                public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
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

                @Override
                public void onUnresolved(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void onManifest(@MaybeNull Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void onResource(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A compound listener.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Compound implements Listener {

                /**
                 * A list of listeners that are represented by this compound instance.
                 */
                private final List<Listener> listeners;

                /**
                 * Creates a new compound listener.
                 *
                 * @param listener A list of listeners that are represented by this compound instance.
                 */
                public Compound(Listener... listener) {
                    this(Arrays.asList(listener));
                }

                /**
                 * Creates a new compound listener.
                 *
                 * @param listeners A list of listeners that are represented by this compound instance.
                 */
                public Compound(List<? extends Listener> listeners) {
                    this.listeners = new ArrayList<Listener>();
                    for (Listener listener : listeners) {
                        if (listener instanceof Listener.Compound) {
                            this.listeners.addAll(((Listener.Compound) listener).listeners);
                        } else if (!(listener instanceof NoOp)) {
                            this.listeners.add(listener);
                        }
                    }
                }

                public void onDiscovery(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onTransformation(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onTransformation(TypeDescription typeDescription, List<Plugin> plugins) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onIgnored(TypeDescription typeDescription, Plugin plugin) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onIgnored(TypeDescription typeDescription, List<Plugin> plugins) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(TypeDescription typeDescription, List<Throwable> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Map<TypeDescription, List<Throwable>> throwables) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onError(Plugin plugin, Throwable throwable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onLiveInitializer(TypeDescription typeDescription, TypeDescription definingType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(TypeDescription typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onUnresolved(String typeName) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onManifest(@MaybeNull Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onResource(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A source for a plugin engine provides binary elements to consider for transformation.
         */
        interface Source {

            /**
             * Initiates reading from a source.
             *
             * @return The origin to read from.
             * @throws IOException If an I/O error occurs.
             */
            Origin read() throws IOException;

            /**
             * An origin for elements.
             */
            interface Origin extends Iterable<Element>, Closeable {

                /**
                 * Indicates that no manifest exists.
                 */
                @AlwaysNull
                Manifest NO_MANIFEST = null;

                /**
                 * Returns the manifest file of the source location or {@code null} if no manifest exists.
                 *
                 * @return This source's manifest or {@code null}.
                 * @throws IOException If an I/O error occurs.
                 */
                @MaybeNull
                Manifest getManifest() throws IOException;

                /**
                 * Creates a class file locator for the represented source. If the class file locator needs to be closed,
                 * it is the responsibility of this origin to close the locator or its underlying resources.
                 *
                 * @param classFileVersion The class file version to consider for multi-release jars or {@code null}
                 *                         if multi-release jars should not be considered.
                 * @return A class file locator for locating class files of this instance.
                 * @throws IOException If an I/O exception occurs.
                 */
                ClassFileLocator toClassFileLocator(@MaybeNull ClassFileVersion classFileVersion) throws IOException;

                /**
                 * An origin implementation for a jar file.
                 */
                class ForJarFile implements Origin {

                    /**
                     * The represented file.
                     */
                    private final JarFile file;

                    /**
                     * Creates a new origin for a jar file.
                     *
                     * @param file The represented file.
                     */
                    public ForJarFile(JarFile file) {
                        this.file = file;
                    }

                    @MaybeNull
                    public Manifest getManifest() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public ClassFileLocator toClassFileLocator(@MaybeNull ClassFileVersion classFileVersion) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void close() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Iterator<Element> iterator() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * An iterator for jar file entries.
                     */
                    protected class JarFileIterator implements Iterator<Element> {

                        /**
                         * The represented enumeration.
                         */
                        private final Enumeration<JarEntry> enumeration;

                        /**
                         * Creates a new jar file iterator.
                         *
                         * @param enumeration The represented enumeration.
                         */
                        protected JarFileIterator(Enumeration<JarEntry> enumeration) {
                            this.enumeration = enumeration;
                        }

                        public boolean hasNext() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Element next() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public void remove() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * An origin that forwards all invocations to a delegate where an {@link ElementMatcher} is applied prior to iteration.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class Filtering implements Origin {

                    /**
                     * The origin to which invocations are delegated.
                     */
                    private final Origin delegate;

                    /**
                     * The element matcher being used to filter elements.
                     */
                    private final ElementMatcher<Element> matcher;

                    /**
                     * {@code true} if the manifest should be retained.
                     */
                    private final boolean manifest;

                    /**
                     * Creates a new filtering origin that retains the delegated origin's manifest.
                     *
                     * @param delegate The origin to which invocations are delegated.
                     * @param matcher  The element matcher being used to filter elements.
                     */
                    public Filtering(Origin delegate, ElementMatcher<Element> matcher) {
                        this(delegate, matcher, true);
                    }

                    /**
                     * Creates a new filtering origin.
                     *
                     * @param delegate The origin to which invocations are delegated.
                     * @param matcher  The element matcher being used to filter elements.
                     * @param manifest {@code true} if the manifest should be retained.
                     */
                    public Filtering(Origin delegate, ElementMatcher<Element> matcher, boolean manifest) {
                        this.delegate = delegate;
                        this.matcher = matcher;
                        this.manifest = manifest;
                    }

                    @MaybeNull
                    public Manifest getManifest() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public ClassFileLocator toClassFileLocator(@MaybeNull ClassFileVersion classFileVersion) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Iterator<Element> iterator() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void close() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * An iterator that applies a filter to observed elements.
                     */
                    private static class FilteringIterator implements Iterator<Element> {

                        /**
                         * The underlying iterator.
                         */
                        private final Iterator<Element> iterator;

                        /**
                         * The element matcher being used to filter elements.
                         */
                        private final ElementMatcher<Element> matcher;

                        /**
                         * The current element or {@code null} if no further elements are available.
                         */
                        @MaybeNull
                        private Element current;

                        /**
                         * Creates a new filtering iterator.
                         *
                         * @param iterator The underlying iterator.
                         * @param matcher  The element matcher being used to filter elements.
                         */
                        private FilteringIterator(Iterator<Element> iterator, ElementMatcher<Element> matcher) {
                            this.iterator = iterator;
                            this.matcher = matcher;
                            Element element;
                            while (iterator.hasNext()) {
                                element = iterator.next();
                                if (matcher.matches(element)) {
                                    current = element;
                                    break;
                                }
                            }
                        }

                        public boolean hasNext() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Element next() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public void remove() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }

            /**
             * Represents a binary element found in a source location.
             */
            interface Element {

                /**
                 * Returns the element's relative path and name. If the name ends with a {@code /}, it represents
                 * a folder.
                 *
                 * @return The element's path and name.
                 */
                String getName();

                /**
                 * Returns an input stream to read this element's binary information. Must not be invoked for
                 * folders.
                 *
                 * @return An input stream that represents this element's binary information.
                 * @throws IOException If an I/O error occurs.
                 */
                InputStream getInputStream() throws IOException;

                /**
                 * Resolves this element to a more specialized form if possible. Doing so allows for performance
                 * optimizations if more specialized formats are available.
                 *
                 * @param type The requested spezialized type.
                 * @param <T>  The requested spezialized type.
                 * @return The resolved element or {@code null} if a transformation is impossible.
                 */
                @MaybeNull
                <T> T resolveAs(Class<T> type);

                /**
                 * An element representation for a byte array.
                 */
                @SuppressFBWarnings(value = "EI_EXPOSE_REP2", justification = "The array is not modified by class contract.")
                @HashCodeAndEqualsPlugin.Enhance
                class ForByteArray implements Element {

                    /**
                     * The element's name.
                     */
                    private final String name;

                    /**
                     * The element's binary representation.
                     */
                    private final byte[] binaryRepresentation;

                    /**
                     * Creates an element that is represented by a byte array.
                     *
                     * @param name                 The element's name.
                     * @param binaryRepresentation The element's binary representation.
                     */
                    public ForByteArray(String name, byte[] binaryRepresentation) {
                        this.name = name;
                        this.binaryRepresentation = binaryRepresentation;
                    }

                    public String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public InputStream getInputStream() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @AlwaysNull
                    public <T> T resolveAs(Class<T> type) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * An element representation for a file.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForFile implements Element {

                    /**
                     * The root folder of the represented source.
                     */
                    private final File root;

                    /**
                     * The file location of the represented file that is located within the root directory.
                     */
                    private final File file;

                    /**
                     * Creates an element representation for a file.
                     *
                     * @param root The root folder of the represented source.
                     * @param file The file location of the represented file that is located within the root directory.
                     */
                    public ForFile(File root, File file) {
                        this.root = root;
                        this.file = file;
                    }

                    public String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public InputStream getInputStream() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @MaybeNull
                    @SuppressWarnings("unchecked")
                    public <T> T resolveAs(Class<T> type) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * Represents a jar file entry as an element.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForJarEntry implements Element {

                    /**
                     * The source's underlying jar file.
                     */
                    private final JarFile file;

                    /**
                     * The entry that is represented by this element.
                     */
                    private final JarEntry entry;

                    /**
                     * Creates a new element representation for a jar file entry.
                     *
                     * @param file  The source's underlying jar file.
                     * @param entry The entry that is represented by this element.
                     */
                    public ForJarEntry(JarFile file, JarEntry entry) {
                        this.file = file;
                        this.entry = entry;
                    }

                    public String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public InputStream getInputStream() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @MaybeNull
                    @SuppressWarnings("unchecked")
                    public <T> T resolveAs(Class<T> type) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * An empty source that does not contain any elements or a manifest.
             */
            enum Empty implements Source, Origin {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Origin read() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public ClassFileLocator toClassFileLocator(@MaybeNull ClassFileVersion classFileVersion) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Manifest getManifest() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterator<Element> iterator() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A compound source that combines multiple sources into a single representation.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Compound implements Source {

                /**
                 * The represented sources.
                 */
                private final Collection<? extends Source> sources;

                /**
                 * Creates a new compound source.
                 *
                 * @param sources The represented sources.
                 */
                public Compound(Collection<? extends Source> sources) {
                    this.sources = sources;
                }

                public Source.Origin read() throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Implements a compound {@link Source.Origin}.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class Origin implements Source.Origin {

                    /**
                     * A list of represented origins.
                     */
                    private final List<Source.Origin> origins;

                    /**
                     * Creates a new compound origin.
                     *
                     * @param origins A list of represented origins.
                     */
                    protected Origin(List<Source.Origin> origins) {
                        this.origins = origins;
                    }

                    public Manifest getManifest() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public ClassFileLocator toClassFileLocator(@MaybeNull ClassFileVersion classFileVersion) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Iterator<Element> iterator() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void close() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A compound iterator that combines several iterables.
                     */
                    protected static class CompoundIterator implements Iterator<Element> {

                        /**
                         * The current iterator or {@code null} if no such iterator is defined.
                         */
                        @MaybeNull
                        private Iterator<? extends Element> current;

                        /**
                         * A backlog of iterables to still consider.
                         */
                        private final Queue<? extends Iterable<? extends Element>> backlog;

                        /**
                         * Creates a compound iterator.
                         *
                         * @param iterables The iterables to consider.
                         */
                        protected CompoundIterator(List<? extends Iterable<? extends Element>> iterables) {
                            backlog = QueueFactory.make(iterables);
                            forward();
                        }

                        public boolean hasNext() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Element next() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        /**
                         * Forwards the iterator to the next relevant iterable.
                         */
                        private void forward() {
                            while ((current == null || !current.hasNext()) && !backlog.isEmpty()) {
                                current = backlog.remove().iterator();
                            }
                        }

                        public void remove() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }

            /**
             * A source that represents a collection of in-memory resources that are represented as byte arrays.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class InMemory implements Source, Origin {

                /**
                 * A mapping of resource names to their binary representation.
                 */
                private final Map<String, byte[]> storage;

                /**
                 * Creates a new in-memory source.
                 *
                 * @param storage A mapping of resource names to their binary representation.
                 */
                public InMemory(Map<String, byte[]> storage) {
                    this.storage = storage;
                }

                public static Source ofTypes(Class<?>... type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static Source ofTypes(Collection<? extends Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static Source ofTypes(Collection<? extends Class<?>> types, Map<ClassFileVersion, Collection<? extends Class<?>>> versionedTypes) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static Source ofTypes(Map<TypeDescription, byte[]> binaryRepresentations) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static Source ofTypes(Map<TypeDescription, byte[]> binaryRepresentations, Map<ClassFileVersion, Map<TypeDescription, byte[]>> versionedBinaryRepresentations) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Origin read() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public ClassFileLocator toClassFileLocator(@MaybeNull ClassFileVersion classFileVersion) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Manifest getManifest() throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterator<Element> iterator() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An iterator that represents map entries as sources.
                 */
                protected static class MapEntryIterator implements Iterator<Element> {

                    /**
                     * The represented iterator.
                     */
                    private final Iterator<Map.Entry<String, byte[]>> iterator;

                    /**
                     * Creates a new map entry iterator.
                     *
                     * @param iterator The represented iterator.
                     */
                    protected MapEntryIterator(Iterator<Map.Entry<String, byte[]>> iterator) {
                        this.iterator = iterator;
                    }

                    public boolean hasNext() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Element next() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void remove() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * Represents the contents of a folder as class files.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForFolder implements Source, Origin {

                /**
                 * The folder to represent.
                 */
                private final File folder;

                /**
                 * Creates a new source representation for a given folder.
                 *
                 * @param folder The folder to represent.
                 */
                public ForFolder(File folder) {
                    this.folder = folder;
                }

                public Origin read() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public ClassFileLocator toClassFileLocator(@MaybeNull ClassFileVersion classFileVersion) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Manifest getManifest() throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterator<Element> iterator() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An iterator that exposes all files within a folder structure as elements.
                 */
                protected class FolderIterator implements Iterator<Element> {

                    /**
                     * A list of files and folders to process with the next processed file at the end of the list.
                     */
                    private final Queue<File> files;

                    /**
                     * Creates a new iterator representation for all files within a folder.
                     *
                     * @param folder The root folder.
                     */
                    protected FolderIterator(File folder) {
                        files = QueueFactory.make();
                        File[] file = folder.listFiles();
                        if (file != null) {
                            for (File candidate : file) {
                                if (!candidate.equals(new File(folder, JarFile.MANIFEST_NAME))) {
                                    files.add(candidate);
                                }
                            }
                        }
                    }

                    public boolean hasNext() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @SuppressFBWarnings(value = "IT_NO_SUCH_ELEMENT", justification = "Exception is thrown by invoking removeFirst on an empty list.")
                    public Element next() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void remove() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * Represents a jar file as a source.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForJarFile implements Source {

                /**
                 * The jar file being represented by this source.
                 */
                private final File file;

                /**
                 * Creates a new source for a jar file.
                 *
                 * @param file The jar file being represented by this source.
                 */
                public ForJarFile(File file) {
                    this.file = file;
                }

                public Origin read() throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A source that applies a filter upon iterating elements.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Filtering implements Source {

                /**
                 * The source to which invocations are delegated.
                 */
                private final Source delegate;

                /**
                 * The element matcher being used to filter elements.
                 */
                private final ElementMatcher<Element> matcher;

                /**
                 * {@code true} if the manifest should be retained.
                 */
                private final boolean manifest;

                /**
                 * Creates a new filtering source that retains the manifest of the delegated source.
                 *
                 * @param delegate The source to which invocations are delegated.
                 * @param matcher  The element matcher being used to filter elements.
                 */
                public Filtering(Source delegate, ElementMatcher<Element> matcher) {
                    this(delegate, matcher, true);
                }

                /**
                 * Creates a new filtering source.
                 *
                 * @param delegate The source to which invocations are delegated.
                 * @param matcher  The element matcher being used to filter elements.
                 * @param manifest {@code true} if the manifest should be retained.
                 */
                public Filtering(Source delegate, ElementMatcher<Element> matcher, boolean manifest) {
                    this.delegate = delegate;
                    this.matcher = matcher;
                    this.manifest = manifest;
                }

                public static Source dropMultiReleaseClassFilesAbove(Source delegate, ClassFileVersion classFileVersion) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static Source dropFolders(Source delegate) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Origin read() throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An element matcher that filters multi-release files above a given version.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class MultiReleaseVersionMatcher implements ElementMatcher<Element> {

                    /**
                     * The latest version to consider.
                     */
                    private final ClassFileVersion classFileVersion;

                    /**
                     * Creates a multi-release version matcher.
                     *
                     * @param classFileVersion The latest class file version to consider.
                     */
                    protected MultiReleaseVersionMatcher(ClassFileVersion classFileVersion) {
                        this.classFileVersion = classFileVersion;
                    }

                    public boolean matches(@MaybeNull Element target) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A matcher that removes folders from the iteration.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected enum NoFolderMatcher implements ElementMatcher<Element> {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public boolean matches(@MaybeNull Element target) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }

        /**
         * A target for a plugin engine represents a sink container for all elements that are supplied by a {@link Source}.
         */
        interface Target {

            /**
             * Initializes this target prior to writing.
             *
             * @param manifest The manifest for the target or {@code null} if no manifest was found.
             * @return The sink to write to.
             * @throws IOException If an I/O error occurs.
             */
            Sink write(@MaybeNull Manifest manifest) throws IOException;

            /**
             * A sink represents an active writing process.
             */
            interface Sink extends Closeable {

                /**
                 * Stores the supplied binary representation of types in this sink.
                 *
                 * @param binaryRepresentations The binary representations to store.
                 * @throws IOException If an I/O error occurs.
                 */
                void store(Map<TypeDescription, byte[]> binaryRepresentations) throws IOException;

                /**
                 * Stores the supplied binary representation of types in this sink.
                 *
                 * @param classFileVersion      The version of the multi-release jar file, which should at least be {@code 8} as previous
                 *                              versions are not recognized by regular class loaders.
                 * @param binaryRepresentations The binary representations to store.
                 * @throws IOException If an I/O error occurs.
                 */
                void store(ClassFileVersion classFileVersion, Map<TypeDescription, byte[]> binaryRepresentations) throws IOException;

                /**
                 * Retains the supplied element in its original form.
                 *
                 * @param element The element to retain.
                 * @throws IOException If an I/O error occurs.
                 */
                void retain(Source.Element element) throws IOException;

                /**
                 * Implements a sink for a jar file.
                 */
                class ForJarOutputStream implements Sink {

                    /**
                     * The output stream to write to.
                     */
                    private final JarOutputStream outputStream;

                    /**
                     * Creates a new sink for a jar file.
                     *
                     * @param outputStream The output stream to write to.
                     */
                    public ForJarOutputStream(JarOutputStream outputStream) {
                        this.outputStream = outputStream;
                    }

                    public void store(Map<TypeDescription, byte[]> binaryRepresentations) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void store(ClassFileVersion classFileVersion, Map<TypeDescription, byte[]> binaryRepresentations) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void retain(Source.Element element) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void close() throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A sink that discards any entry.
             */
            enum Discarding implements Target, Sink {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Sink write(@MaybeNull Manifest manifest) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void store(Map<TypeDescription, byte[]> binaryRepresentations) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void store(ClassFileVersion classFileVersion, Map<TypeDescription, byte[]> binaryRepresentations) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void retain(Source.Element element) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A sink that stores all elements in a memory map.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class InMemory implements Target, Sink {

                /**
                 * The map for storing all elements being received.
                 */
                @HashCodeAndEqualsPlugin.Identity
                private final Map<String, byte[]> storage;

                /**
                 * Creates a new in-memory storage.
                 */
                public InMemory() {
                    this(new HashMap<String, byte[]>());
                }

                /**
                 * Creates a new in-memory storage.
                 *
                 * @param storage The map for storing all elements being received.
                 */
                public InMemory(Map<String, byte[]> storage) {
                    this.storage = storage;
                }

                public Sink write(@MaybeNull Manifest manifest) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void store(Map<TypeDescription, byte[]> binaryRepresentations) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void store(ClassFileVersion classFileVersion, Map<TypeDescription, byte[]> binaryRepresentations) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void retain(Source.Element element) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Map<String, byte[]> getStorage() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Map<String, byte[]> toTypeMap() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Map<String, byte[]> toTypeMap(ClassFileVersion classFileVersion) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * Represents a folder as the target for a plugin engine's application.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForFolder implements Target, Sink {

                /**
                 * The folder that is represented by this instance.
                 */
                private final File folder;

                /**
                 * {@code true} if retained files should be linked and not copied.
                 */
                private final boolean link;

                /**
                 * Creates a new target for a folder.
                 *
                 * @param folder The folder that is represented by this instance.
                 */
                public ForFolder(File folder) {
                    this(folder, false);
                }

                /**
                 * Creates a new target for a folder.
                 *
                 * @param folder The folder that is represented by this instance.
                 * @param link   {@code true} if retained files should be linked and not copied.
                 */
                public ForFolder(File folder, boolean link) {
                    this.folder = folder;
                    this.link = link;
                }

                /**
                 * Stores binary representations to a folder.
                 *
                 * @param folder                The base folder.
                 * @param binaryRepresentations The binary representations to store.
                 * @throws IOException If an I/O exception occurs.
                 */
                private static void doStore(File folder, Map<TypeDescription, byte[]> binaryRepresentations) throws IOException {
                    for (Map.Entry<TypeDescription, byte[]> entry : binaryRepresentations.entrySet()) {
                        File target = FileSystem.validated(folder, new File(folder, entry.getKey().getInternalName() + ClassFileLocator.CLASS_FILE_EXTENSION));
                        if (!target.getParentFile().isDirectory() && !target.getParentFile().mkdirs()) {
                            throw new IOException("Could not create directory: " + target.getParent());
                        }
                        OutputStream outputStream = new FileOutputStream(target);
                        try {
                            outputStream.write(entry.getValue());
                        } finally {
                            outputStream.close();
                        }
                    }
                }

                public Sink write(@MaybeNull Manifest manifest) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void store(Map<TypeDescription, byte[]> binaryRepresentations) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void store(ClassFileVersion classFileVersion, Map<TypeDescription, byte[]> binaryRepresentations) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void retain(Source.Element element) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * Represents a jar file as a target.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForJarFile implements Target {

                /**
                 * The jar file that is represented by this target.
                 */
                private final File file;

                /**
                 * Creates a new target for a jar file.
                 *
                 * @param file The jar file that is represented by this target.
                 */
                public ForJarFile(File file) {
                    this.file = file;
                }

                public Sink write(@MaybeNull Manifest manifest) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A dispatcher to execute a plugin engine transformation. A dispatcher will receive all work assignments prior to the invocation
         * of complete. After registering and eventually completing the supplied work, the close method will always be called. Any dispatcher
         * will only be used once and from a single thread.
         */
        interface Dispatcher extends Closeable {

            /**
             * Accepts a new work assignment.
             *
             * @param work  The work to handle prefixed by a preprocessing step.
             * @param eager {@code true} if the processing does not need to be deferred until all preprocessing is complete.
             * @throws IOException If an I/O exception occurs.
             */
            void accept(Callable<? extends Callable<? extends Materializable>> work, boolean eager) throws IOException;

            /**
             * Completes the work being handled.
             *
             * @throws IOException If an I/O exception occurs.
             */
            void complete() throws IOException;

            /**
             * The result of a work assignment that needs to be invoked from the main thread that triggers a dispatchers life-cycle methods.
             */
            interface Materializable {

                /**
                 * Materializes this work result and adds any results to the corresponding collection.
                 *
                 * @param sink        The sink to write any work to.
                 * @param transformed A list of all types that are transformed.
                 * @param failed      A mapping of all types that failed during transformation to the exceptions that explain the failure.
                 * @param unresolved  A list of type names that could not be resolved.
                 * @throws IOException If an I/O exception occurs.
                 */
                void materialize(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) throws IOException;

                /**
                 * A materializable for a successfully transformed type.
                 */
                class ForTransformedElement implements Materializable {

                    /**
                     * The multi-release class file version number or {@code null} if a regular class.
                     */
                    @MaybeNull
                    private final ClassFileVersion classFileVersion;

                    /**
                     * The type that has been transformed.
                     */
                    private final DynamicType dynamicType;

                    /**
                     * Creates a new materializable for a successfully transformed type.
                     *
                     * @param classFileVersion The multi-release class file version number or {@code null} if a regular class.
                     * @param dynamicType      The type that has been transformed.
                     */
                    protected ForTransformedElement(@MaybeNull ClassFileVersion classFileVersion, DynamicType dynamicType) {
                        this.classFileVersion = classFileVersion;
                        this.dynamicType = dynamicType;
                    }

                    public void materialize(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A materializable for an element that is retained in its original state.
                 */
                class ForRetainedElement implements Materializable {

                    /**
                     * The retained element.
                     */
                    private final Source.Element element;

                    /**
                     * Creates a new materializable for a retained element.
                     *
                     * @param element The retained element.
                     */
                    protected ForRetainedElement(Source.Element element) {
                        this.element = element;
                    }

                    public void materialize(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A materializable for an element that failed to be transformed.
                 */
                class ForFailedElement implements Materializable {

                    /**
                     * The element for which the transformation failed.
                     */
                    private final Source.Element element;

                    /**
                     * The type description for the represented type.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * A non-empty list of errors that occurred when attempting the transformation.
                     */
                    private final List<Throwable> errored;

                    /**
                     * Creates a new materializable for an element that failed to be transformed.
                     *
                     * @param element         The element for which the transformation failed.
                     * @param typeDescription The type description for the represented type.
                     * @param errored         A non-empty list of errors that occurred when attempting the transformation.
                     */
                    protected ForFailedElement(Source.Element element, TypeDescription typeDescription, List<Throwable> errored) {
                        this.element = element;
                        this.typeDescription = typeDescription;
                        this.errored = errored;
                    }

                    public void materialize(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A materializable for an element that could not be resolved.
                 */
                class ForUnresolvedElement implements Materializable {

                    /**
                     * The element that could not be resolved.
                     */
                    private final Source.Element element;

                    /**
                     * The name of the type that was deducted for this element.
                     */
                    private final String typeName;

                    /**
                     * Creates a new materializable for an element that could not be resolved.
                     *
                     * @param element  The element that could not be resolved.
                     * @param typeName The name of the type that was deducted for this element.
                     */
                    protected ForUnresolvedElement(Source.Element element, String typeName) {
                        this.element = element;
                        this.typeName = typeName;
                    }

                    public void materialize(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) throws IOException {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A factory that is used for creating a dispatcher that is used for a specific plugin engine application.
             */
            interface Factory {

                /**
                 * Creates a new dispatcher.
                 *
                 * @param sink        The sink to write any work to.
                 * @param transformed A list of all types that are transformed.
                 * @param failed      A mapping of all types that failed during transformation to the exceptions that explain the failure.
                 * @param unresolved  A list of type names that could not be resolved.
                 * @return The dispatcher to use.
                 */
                Dispatcher make(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved);
            }

            /**
             * A dispatcher that applies transformation upon discovery.
             */
            class ForSerialTransformation implements Dispatcher {

                /**
                 * The sink to write any work to.
                 */
                private final Target.Sink sink;

                /**
                 * A list of all types that are transformed.
                 */
                private final List<TypeDescription> transformed;

                /**
                 * A mapping of all types that failed during transformation to the exceptions that explain the failure.
                 */
                private final Map<TypeDescription, List<Throwable>> failed;

                /**
                 * A list of type names that could not be resolved.
                 */
                private final List<String> unresolved;

                /**
                 * A list of deferred processings.
                 */
                private final List<Callable<? extends Materializable>> preprocessings;

                /**
                 * Creates a dispatcher for a serial transformation.
                 *
                 * @param sink        The sink to write any work to.
                 * @param transformed A list of all types that are transformed.
                 * @param failed      A mapping of all types that failed during transformation to the exceptions that explain the failure.
                 * @param unresolved  A list of type names that could not be resolved.
                 */
                protected ForSerialTransformation(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) {
                    this.sink = sink;
                    this.transformed = transformed;
                    this.failed = failed;
                    this.unresolved = unresolved;
                    preprocessings = new ArrayList<Callable<? extends Materializable>>();
                }

                public void accept(Callable<? extends Callable<? extends Materializable>> work, boolean eager) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void complete() throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A factory for creating a serial dispatcher.
                 */
                public enum Factory implements Dispatcher.Factory {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public Dispatcher make(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A dispatcher that applies transformations within one or more threads in parallel to the default transformer.
             */
            class ForParallelTransformation implements Dispatcher {

                /**
                 * The target sink.
                 */
                private final Target.Sink sink;

                /**
                 * A list of all types that are transformed.
                 */
                private final List<TypeDescription> transformed;

                /**
                 * A mapping of all types that failed during transformation to the exceptions that explain the failure.
                 */
                private final Map<TypeDescription, List<Throwable>> failed;

                /**
                 * A list of type names that could not be resolved.
                 */
                private final List<String> unresolved;

                /**
                 * A completion service for all preprocessings.
                 */
                private final CompletionService<Callable<Materializable>> preprocessings;

                /**
                 * A completion service for all materializers.
                 */
                private final CompletionService<Materializable> materializers;

                /**
                 * A count of deferred processings.
                 */
                private int deferred;

                /**
                 * A collection of futures that are currently scheduled.
                 */
                private final Set<Future<?>> futures;

                /**
                 * Creates a new dispatcher that applies transformations in parallel.
                 *
                 * @param executor    The executor to delegate any work to.
                 * @param sink        The target sink.
                 * @param transformed A list of all types that are transformed.
                 * @param failed      A mapping of all types that failed during transformation to the exceptions that explain the failure.
                 * @param unresolved  A list of type names that could not be resolved.
                 */
                protected ForParallelTransformation(Executor executor, Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) {
                    this.sink = sink;
                    this.transformed = transformed;
                    this.failed = failed;
                    this.unresolved = unresolved;
                    preprocessings = new ExecutorCompletionService<Callable<Materializable>>(executor);
                    materializers = new ExecutorCompletionService<Materializable>(executor);
                    futures = new HashSet<Future<?>>();
                }

                @SuppressWarnings("unchecked")
                public void accept(Callable<? extends Callable<? extends Materializable>> work, boolean eager) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void complete() throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A parallel dispatcher that shuts down its executor service upon completion of a plugin engine's application.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class WithThrowawayExecutorService extends ForParallelTransformation {

                    /**
                     * The executor service to delegate any work to.
                     */
                    private final ExecutorService executorService;

                    /**
                     * Creates a new dispatcher that applies transformations in parallel and that closes the supplies executor service.
                     *
                     * @param executorService The executor service to delegate any work to.
                     * @param sink            The target sink.
                     * @param transformed     A list of all types that are transformed.
                     * @param failed          A mapping of all types that failed during transformation to the exceptions that explain the failure.
                     * @param unresolved      A list of type names that could not be resolved.
                     */
                    protected WithThrowawayExecutorService(ExecutorService executorService, Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) {
                        super(executorService, sink, transformed, failed, unresolved);
                        this.executorService = executorService;
                    }

                    @Override
                    public void close() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A factory for a parallel executor service that creates a new executor service on each plugin engine application.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    public static class Factory implements Dispatcher.Factory {

                        /**
                         * The amount of threads to create in the throw-away executor service.
                         */
                        private final int threads;

                        /**
                         * Creates a new factory.
                         *
                         * @param threads The amount of threads to create in the throw-away executor service.
                         */
                        public Factory(int threads) {
                            this.threads = threads;
                        }

                        public Dispatcher make(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A factory for a dispatcher that uses a given executor service for parallel dispatching.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class Factory implements Dispatcher.Factory {

                    /**
                     * The executor to use.
                     */
                    private final Executor executor;

                    /**
                     * Creates a new dispatcher factory for parallel dispatching using the supplied executor.
                     *
                     * @param executor The executor to use.
                     */
                    public Factory(Executor executor) {
                        this.executor = executor;
                    }

                    public Dispatcher make(Target.Sink sink, List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * An eager materialization that does not defer processing after preprocessing.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class EagerWork implements Callable<Materializable> {

                    /**
                     * The work to apply.
                     */
                    private final Callable<? extends Callable<? extends Materializable>> work;

                    /**
                     * Creates an eager work resolution.
                     *
                     * @param work The work to apply.
                     */
                    protected EagerWork(Callable<? extends Callable<? extends Materializable>> work) {
                        this.work = work;
                    }

                    public Materializable call() throws Exception {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }

        /**
         * A summary of the application of a {@link Engine} to a source and target.
         */
        class Summary {

            /**
             * A list of all types that were transformed.
             */
            private final List<TypeDescription> transformed;

            /**
             * A mapping of all types that failed during transformation to the exceptions that explain the failure.
             */
            private final Map<TypeDescription, List<Throwable>> failed;

            /**
             * A list of type names that could not be resolved.
             */
            private final List<String> unresolved;

            /**
             * Creates a new summary.
             *
             * @param transformed A list of all types that were transformed.
             * @param failed      A mapping of all types that failed during transformation to the exceptions that explain the failure.
             * @param unresolved  A list of type names that could not be resolved.
             */
            public Summary(List<TypeDescription> transformed, Map<TypeDescription, List<Throwable>> failed, List<String> unresolved) {
                this.transformed = transformed;
                this.failed = failed;
                this.unresolved = unresolved;
            }

            public List<TypeDescription> getTransformed() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Map<TypeDescription, List<Throwable>> getFailed() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public List<String> getUnresolved() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public int hashCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public boolean equals(@MaybeNull Object other) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An abstract base implementation of a plugin engine.
         */
        abstract class AbstractBase implements Engine {

            public Engine withErrorHandlers(ErrorHandler... errorHandler) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine withParallelTransformation(int threads) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Summary apply(File source, File target, Factory... factory) throws IOException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Summary apply(File source, File target, List<? extends Factory> factories) throws IOException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Summary apply(Source source, Target target, Factory... factory) throws IOException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A default implementation of a plugin engine.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Default extends AbstractBase {

            /**
             * The Byte Buddy instance to use.
             */
            private final ByteBuddy byteBuddy;

            /**
             * The type strategy to use.
             */
            private final TypeStrategy typeStrategy;

            /**
             * The pool strategy to use.
             */
            private final PoolStrategy poolStrategy;

            /**
             * The class file locator to use.
             */
            private final ClassFileLocator classFileLocator;

            /**
             * The class file version to use for multi-release jars, or {@code null}.
             */
            @MaybeNull
            @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
            private final ClassFileVersion classFileVersion;

            /**
             * The listener to use.
             */
            private final Listener listener;

            /**
             * The error handler to use.
             */
            private final ErrorHandler errorHandler;

            /**
             * The dispatcher factory to use.
             */
            private final Dispatcher.Factory dispatcherFactory;

            /**
             * A matcher for types to exclude from transformation.
             */
            private final ElementMatcher.Junction<? super TypeDescription> ignoredTypeMatcher;

            /**
             * Creates a new default plugin engine that rebases types and fails fast and on unresolved types and on live initializers.
             */
            public Default() {
                this(new ByteBuddy());
            }

            /**
             * Creates a new default plugin engine that rebases types and fails fast and on unresolved types and on live initializers.
             *
             * @param byteBuddy The Byte Buddy instance to use.
             */
            public Default(ByteBuddy byteBuddy) {
                this(byteBuddy, TypeStrategy.Default.REBASE);
            }

            /**
             * Creates a new default plugin engine.
             *
             * @param byteBuddy    The Byte Buddy instance to use.
             * @param typeStrategy The type strategy to use.
             */
            protected Default(ByteBuddy byteBuddy, TypeStrategy typeStrategy) {
                this(byteBuddy, typeStrategy, PoolStrategy.Default.FAST, ClassFileLocator.NoOp.INSTANCE, null, Listener.NoOp.INSTANCE, new ErrorHandler.Compound(ErrorHandler.Failing.FAIL_FAST, ErrorHandler.Enforcing.ALL_TYPES_RESOLVED, ErrorHandler.Enforcing.NO_LIVE_INITIALIZERS), Dispatcher.ForSerialTransformation.Factory.INSTANCE, none());
            }

            /**
             * Creates a new default plugin engine.
             *
             * @param byteBuddy          The Byte Buddy instance to use.
             * @param typeStrategy       The type strategy to use.
             * @param poolStrategy       The pool strategy to use.
             * @param classFileLocator   The class file locator to use.
             * @param classFileVersion   The class file version to use for multi-release jars, or {@code null}.
             * @param listener           The listener to use.
             * @param errorHandler       The error handler to use.
             * @param dispatcherFactory  The dispatcher factory to use.
             * @param ignoredTypeMatcher A matcher for types to exclude from transformation.
             */
            protected Default(ByteBuddy byteBuddy, TypeStrategy typeStrategy, PoolStrategy poolStrategy, ClassFileLocator classFileLocator, @MaybeNull ClassFileVersion classFileVersion, Listener listener, ErrorHandler errorHandler, Dispatcher.Factory dispatcherFactory, ElementMatcher.Junction<? super TypeDescription> ignoredTypeMatcher) {
                this.byteBuddy = byteBuddy;
                this.typeStrategy = typeStrategy;
                this.poolStrategy = poolStrategy;
                this.classFileLocator = classFileLocator;
                this.classFileVersion = classFileVersion;
                this.listener = listener;
                this.errorHandler = errorHandler;
                this.dispatcherFactory = dispatcherFactory;
                this.ignoredTypeMatcher = ignoredTypeMatcher;
            }

            public static Engine of(EntryPoint entryPoint, ClassFileVersion classFileVersion, MethodNameTransformer methodNameTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Set<String> scan(ClassLoader classLoader) throws IOException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @SuppressWarnings("unchecked")
            public static void main(String... argument) throws ClassNotFoundException, IOException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine with(ByteBuddy byteBuddy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine with(TypeStrategy typeStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine with(PoolStrategy poolStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine with(ClassFileLocator classFileLocator) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine with(@MaybeNull ClassFileVersion classFileVersion) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine with(Listener listener) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine withoutErrorHandlers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine withErrorHandlers(List<? extends ErrorHandler> errorHandlers) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine with(Dispatcher.Factory dispatcherFactory) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Engine ignore(ElementMatcher<? super TypeDescription> matcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Summary apply(Source source, Target target, List<? extends Plugin.Factory> factories) throws IOException {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A class file locator that shadows a given {@link Source.Element}'s type with the explicit element.
             * This avoids that caching yields the wrong class file in case of multi-release jars.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class SourceEntryPrependingClassFileLocator implements ClassFileLocator {

                /**
                 * The name of the represented type.
                 */
                private final String name;

                /**
                 * The corresponding source element.
                 */
                private final Source.Element element;

                /**
                 * The actual class file locator to query for all other types.
                 */
                private final ClassFileLocator delegate;

                /**
                 * Creates a class file locator that prepends a {@link Source.Element}.
                 *
                 * @param name     The name of the represented type.
                 * @param element  The corresponding source element.
                 * @param delegate The actual class file locator to query for all other types.
                 */
                protected SourceEntryPrependingClassFileLocator(String name, Source.Element element, ClassFileLocator delegate) {
                    this.name = name;
                    this.element = element;
                    this.delegate = delegate;
                }

                public Resolution locate(String name) throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void close() throws IOException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A preprocessor for a parallel plugin engine.
             */
            private class Preprocessor implements Callable<Callable<? extends Dispatcher.Materializable>> {

                /**
                 * The processed element.
                 */
                private final Source.Element element;

                /**
                 * The name of the processed type.
                 */
                private final String typeName;

                /**
                 * The class file locator to use.
                 */
                private final ClassFileLocator classFileLocator;

                /**
                 * The multi-release class file version or {@code null} for a regular class.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final ClassFileVersion classFileVersion;

                /**
                 * The type pool to use.
                 */
                private final TypePool typePool;

                /**
                 * The listener to notify.
                 */
                private final Listener listener;

                /**
                 * The plugins to apply.
                 */
                private final List<Plugin> plugins;

                /**
                 * The plugins with preprocessors to preprocess.
                 */
                private final List<WithPreprocessor> preprocessors;

                /**
                 * Creates a new preprocessor.
                 *
                 * @param element          The processed element.
                 * @param typeName         The name of the processed type.
                 * @param classFileLocator The class file locator to use.
                 * @param classFileVersion The multi-release class file version or {@code null} for a regular class.
                 * @param typePool         The type pool to use.
                 * @param listener         The listener to notify.
                 * @param plugins          The plugins to apply.
                 * @param preprocessors    The plugins with preprocessors to preprocess.
                 */
                private Preprocessor(Source.Element element, String typeName, ClassFileLocator classFileLocator, @MaybeNull ClassFileVersion classFileVersion, TypePool typePool, Listener listener, List<Plugin> plugins, List<WithPreprocessor> preprocessors) {
                    this.element = element;
                    this.typeName = typeName;
                    this.classFileLocator = classFileLocator;
                    this.classFileVersion = classFileVersion;
                    this.typePool = typePool;
                    this.listener = listener;
                    this.plugins = plugins;
                    this.preprocessors = preprocessors;
                }

                public Callable<Dispatcher.Materializable> call() throws Exception {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A resolved materializable.
                 */
                private class Resolved implements Callable<Dispatcher.Materializable> {

                    /**
                     * The multi-release Java version number or {@code null} if a regular class.
                     */
                    @MaybeNull
                    private final ClassFileVersion classFileVersion;

                    /**
                     * A description of the resolved type.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * Creates a new resolved materializable.
                     *
                     * @param classFileVersion The multi-release Java version number or {@code null} if a regular class.
                     * @param typeDescription  A description of the resolved type.
                     */
                    private Resolved(@MaybeNull ClassFileVersion classFileVersion, TypeDescription typeDescription) {
                        this.classFileVersion = classFileVersion;
                        this.typeDescription = typeDescription;
                    }

                    public Dispatcher.Materializable call() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A materializable for an ignored element.
                 */
                private class Ignored implements Callable<Dispatcher.Materializable> {

                    /**
                     * A description of the ignored type.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * A materializable for an ignored element.
                     *
                     * @param typeDescription A description of the ignored type.
                     */
                    private Ignored(TypeDescription typeDescription) {
                        this.typeDescription = typeDescription;
                    }

                    public Dispatcher.Materializable call() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A materializable that represents an unresolved type.
                 */
                private class Unresolved implements Callable<Dispatcher.Materializable> {

                    public Dispatcher.Materializable call() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }
    }

    /**
     * A non-operational plugin that does not instrument any type. This plugin does not need to be closed.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class NoOp implements Plugin, Plugin.Factory {

        public Plugin make() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean matches(@MaybeNull TypeDescription target) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public DynamicType.Builder<?> apply(DynamicType.Builder<?> builder, TypeDescription typeDescription, ClassFileLocator classFileLocator) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void close() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * An abstract base for a {@link Plugin} that matches types by a given {@link ElementMatcher}.
     */
    @HashCodeAndEqualsPlugin.Enhance
    abstract class ForElementMatcher implements Plugin {

        /**
         * The element matcher to apply.
         */
        private final ElementMatcher<? super TypeDescription> matcher;

        /**
         * Creates a new plugin that matches types using an element matcher.
         *
         * @param matcher The element matcher to apply.
         */
        protected ForElementMatcher(ElementMatcher<? super TypeDescription> matcher) {
            this.matcher = matcher;
        }

        public boolean matches(@MaybeNull TypeDescription target) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
