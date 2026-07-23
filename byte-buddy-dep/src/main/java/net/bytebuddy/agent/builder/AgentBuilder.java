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
package net.bytebuddy.agent.builder;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.NamingStrategy;
import net.bytebuddy.asm.Advice;
import net.bytebuddy.asm.AsmVisitorWrapper;
import net.bytebuddy.build.AccessControllerPlugin;
import net.bytebuddy.build.EntryPoint;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.build.Plugin;
import net.bytebuddy.build.SafeVarargsPlugin;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.modifier.FieldManifestation;
import net.bytebuddy.description.modifier.MethodManifestation;
import net.bytebuddy.description.modifier.Ownership;
import net.bytebuddy.description.modifier.TypeManifestation;
import net.bytebuddy.description.modifier.Visibility;
import net.bytebuddy.description.type.PackageDescription;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.NexusAccessor;
import net.bytebuddy.dynamic.TypeResolutionStrategy;
import net.bytebuddy.dynamic.VisibilityBridgeStrategy;
import net.bytebuddy.dynamic.loading.ClassInjector;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.dynamic.loading.ClassReloadingStrategy;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.dynamic.scaffold.TypeValidation;
import net.bytebuddy.dynamic.scaffold.inline.MethodNameTransformer;
import net.bytebuddy.dynamic.scaffold.subclass.ConstructorStrategy;
import net.bytebuddy.implementation.ExceptionMethod;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.LoadedTypeInitializer;
import net.bytebuddy.implementation.MethodCall;
import net.bytebuddy.implementation.auxiliary.AuxiliaryType;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.implementation.bytecode.Duplication;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.TypeCreation;
import net.bytebuddy.implementation.bytecode.assign.Assigner;
import net.bytebuddy.implementation.bytecode.assign.TypeCasting;
import net.bytebuddy.implementation.bytecode.collection.ArrayFactory;
import net.bytebuddy.implementation.bytecode.constant.ClassConstant;
import net.bytebuddy.implementation.bytecode.constant.IntegerConstant;
import net.bytebuddy.implementation.bytecode.constant.TextConstant;
import net.bytebuddy.implementation.bytecode.member.FieldAccess;
import net.bytebuddy.implementation.bytecode.member.MethodInvocation;
import net.bytebuddy.implementation.bytecode.member.MethodReturn;
import net.bytebuddy.implementation.bytecode.member.MethodVariableAccess;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.matcher.ElementMatchers;
import net.bytebuddy.matcher.LatentMatcher;
import net.bytebuddy.pool.TypePool;
import net.bytebuddy.utility.CompoundList;
import net.bytebuddy.utility.JavaConstant;
import net.bytebuddy.utility.JavaModule;
import net.bytebuddy.utility.JavaType;
import net.bytebuddy.utility.dispatcher.JavaDispatcher;
import net.bytebuddy.utility.nullability.AlwaysNull;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import java.io.File;
import java.io.IOException;
import java.io.NotSerializableException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintStream;
import java.io.Serializable;
import java.lang.instrument.ClassDefinition;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.IllegalClassFormatException;
import java.lang.instrument.Instrumentation;
import java.lang.instrument.UnmodifiableClassException;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.PrivilegedAction;
import java.security.ProtectionDomain;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import static net.bytebuddy.matcher.ElementMatchers.any;
import static net.bytebuddy.matcher.ElementMatchers.hasMethodName;
import static net.bytebuddy.matcher.ElementMatchers.isBootstrapClassLoader;
import static net.bytebuddy.matcher.ElementMatchers.isConstructor;
import static net.bytebuddy.matcher.ElementMatchers.isExtensionClassLoader;
import static net.bytebuddy.matcher.ElementMatchers.isSynthetic;
import static net.bytebuddy.matcher.ElementMatchers.nameStartsWith;
import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.not;
import static net.bytebuddy.matcher.ElementMatchers.returns;
import static net.bytebuddy.matcher.ElementMatchers.supportsModules;
import static net.bytebuddy.matcher.ElementMatchers.takesArgument;
import static net.bytebuddy.matcher.ElementMatchers.takesArguments;

/**
 * <p>
 * An agent builder provides a convenience API for defining a
 * <a href="http://docs.oracle.com/javase/6/docs/api/java/lang/instrument/package-summary.html">Java agent</a>. By default,
 * this transformation is applied by rebasing the type if not specified otherwise by setting a
 * {@link TypeStrategy}.
 * </p>
 * <p>
 * When defining several {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s, the agent builder always
 * applies the transformers that were supplied with the last applicable matcher. Therefore, more general transformers
 * should be defined first.
 * </p>
 * <p>
 * <b>Note</b>: Any transformation is performed using the {@code java.security.AccessControlContext} of an agent's creator.
 * </p>
 * <p>
 * <b>Important</b>: Types that implement lambda expressions (functional interfaces) are not instrumented by default but
 * only when enabling the builder's {@link LambdaInstrumentationStrategy}.
 * </p>
 */
@SuppressWarnings("overloads")
public interface AgentBuilder {

    /**
     * Defines the given {@link net.bytebuddy.ByteBuddy} instance to be used by the created agent.
     *
     * @param byteBuddy The Byte Buddy instance to be used.
     * @return A new instance of this agent builder which makes use of the given {@code byteBuddy} instance.
     */
    AgentBuilder with(ByteBuddy byteBuddy);

    /**
     * Defines the given {@link net.bytebuddy.agent.builder.AgentBuilder.Listener} to be notified by the created agent.
     * The given listener is notified after any other listener that is already registered. If a listener is registered
     * twice, it is also notified twice.
     *
     * @param listener The listener to be notified.
     * @return A new instance of this agent builder which creates an agent that informs the given listener about
     * events.
     */
    AgentBuilder with(Listener listener);

    /**
     * Defines a circularity lock that is acquired upon executing code that potentially loads new classes. While the
     * lock is acquired, any class file transformer refrains from transforming any classes. By default, all created
     * agents use a shared {@link CircularityLock} to avoid that any classes that are required to execute an agent
     * causes a {@link ClassCircularityError}.
     *
     * @param circularityLock The circularity lock to use.
     * @return A new instance of this agent builder which creates an agent that uses the supplied circularity lock.
     */
    AgentBuilder with(CircularityLock circularityLock);

    /**
     * Defines the use of the given type locator for locating a {@link TypeDescription} for an instrumented type.
     *
     * @param poolStrategy The type locator to use.
     * @return A new instance of this agent builder which uses the given type locator for looking up class files.
     */
    AgentBuilder with(PoolStrategy poolStrategy);

    /**
     * Defines the use of the given location strategy for locating binary data to given class names.
     *
     * @param locationStrategy The location strategy to use.
     * @return A new instance of this agent builder which uses the given location strategy for looking up class files.
     */
    AgentBuilder with(LocationStrategy locationStrategy);

    /**
     * Registers an additional class file locator for types that are globally available but cannot be located
     * otherwise. Typically, those types are injected classes into the boot loader.
     *
     * @param classFileLocator The class file locator to add.
     * @return A new instance of this agent builder which uses the given class file locator for global type lookup.
     */
    AgentBuilder with(ClassFileLocator classFileLocator);

    /**
     * Defines how types should be transformed, e.g. if they should be rebased or redefined by the created agent.
     *
     * @param typeStrategy The type strategy to use.
     * @return A new instance of this agent builder which uses the given type strategy.
     */
    AgentBuilder with(TypeStrategy typeStrategy);

    /**
     * Defines a given initialization strategy to be applied to generated types. An initialization strategy is responsible
     * for setting up a type after it was loaded. This initialization must be performed after the transformation because
     * a Java agent is only invoked before loading a type. By default, the initialization logic is added to a class's type
     * initializer which queries a global object for any objects that are to be injected into the generated type.
     *
     * @param initializationStrategy The initialization strategy to use.
     * @return A new instance of this agent builder that applies the given initialization strategy.
     */
    AgentBuilder with(InitializationStrategy initializationStrategy);

    /**
     * <p>
     * Specifies a strategy for modifying types that were already loaded prior to the installation of this transformer.
     * </p>
     * <p>
     * <b>Note</b>: Defining a redefinition strategy resets any refinements of a previously set redefinition strategy.
     * </p>
     * <p>
     * <b>Important</b>: Most JVMs do not support changes of a class's structure after a class was already
     * loaded. Therefore, it is typically required that this class file transformer was built while enabling
     * {@link AgentBuilder#disableClassFormatChanges()}.
     * </p>
     *
     * @param redefinitionStrategy The redefinition strategy to apply.
     * @return A new instance of this agent builder that applies the given redefinition strategy.
     */
    RedefinitionListenable.WithoutBatchStrategy with(RedefinitionStrategy redefinitionStrategy);

    /**
     * <p>
     * Enables or disables management of the JVM's {@code LambdaMetafactory} which is responsible for creating classes that
     * implement lambda expressions. Without this feature enabled, classes that are represented by lambda expressions are
     * not instrumented by the JVM such that Java agents have no effect on them when a lambda expression's class is loaded
     * for the first time.
     * </p>
     * <p>
     * When activating this feature, Byte Buddy instruments the {@code LambdaMetafactory} and takes over the responsibility
     * of creating classes that represent lambda expressions. In doing so, Byte Buddy has the opportunity to apply the built
     * class file transformer. If the current VM does not support lambda expressions, activating this feature has no effect.
     * </p>
     * <p>
     * <b>Important</b>: If this feature is active, it is important to release the built class file transformer when
     * deactivating it. Normally, it is sufficient to call {@link Instrumentation#removeTransformer(ClassFileTransformer)}.
     * When this feature is enabled, it is however also required to invoke
     * {@link LambdaInstrumentationStrategy#release(ClassFileTransformer, Instrumentation)}. Otherwise, the executing VMs class
     * loader retains a reference to the class file transformer what can cause a memory leak.
     * </p>
     *
     * @param lambdaInstrumentationStrategy {@code true} if this feature should be enabled.
     * @return A new instance of this agent builder where this feature is explicitly enabled or disabled.
     */
    AgentBuilder with(LambdaInstrumentationStrategy lambdaInstrumentationStrategy);

    /**
     * Specifies a strategy to be used for resolving {@link TypeDescription} for any type handled by the created transformer.
     *
     * @param descriptionStrategy The description strategy to use.
     * @return A new instance of this agent builder that applies the given description strategy.
     */
    AgentBuilder with(DescriptionStrategy descriptionStrategy);

    /**
     * Specifies a fallback strategy to that this agent builder applies upon installing an agent and during class file transformation.
     *
     * @param fallbackStrategy The fallback strategy to be used.
     * @return A new agent builder that applies the supplied fallback strategy.
     */
    AgentBuilder with(FallbackStrategy fallbackStrategy);

    /**
     * Specifies a class file buffer strategy that determines the use of the buffer supplied to a class file transformer.
     *
     * @param classFileBufferStrategy The class file buffer strategy to use.
     * @return A new agent builder that applies the supplied class file buffer strategy.
     */
    AgentBuilder with(ClassFileBufferStrategy classFileBufferStrategy);

    /**
     * Adds an installation listener that is notified during installation events. Installation listeners are only invoked if
     * a class file transformer is installed using this agent builder's installation methods and uninstalled via the created
     * {@link ResettableClassFileTransformer}'s {@code reset} methods.
     *
     * @param installationListener The installation listener to register.
     * @return A new agent builder that applies the supplied installation listener.
     */
    AgentBuilder with(InstallationListener installationListener);

    /**
     * Defines a strategy for injecting auxiliary types into the target class loader.
     *
     * @param injectionStrategy The injection strategy to use.
     * @return A new agent builder with the supplied injection strategy configured.
     */
    AgentBuilder with(InjectionStrategy injectionStrategy);

    /**
     * Adds a decorator for the created class file transformer.
     *
     * @param transformerDecorator A decorator to wrap the created class file transformer.
     * @return A new agent builder that applies the supplied transformer decorator.
     */
    AgentBuilder with(TransformerDecorator transformerDecorator);

    /**
     * Enables the use of the given native method prefix for instrumented methods. Note that this prefix is also
     * applied when preserving non-native methods. The use of this prefix is also registered when installing the
     * final agent with an {@link java.lang.instrument.Instrumentation}.
     *
     * @param prefix The prefix to be used.
     * @return A new instance of this agent builder which uses the given native method prefix.
     */
    AgentBuilder enableNativeMethodPrefix(String prefix);

    /**
     * Disables the use of a native method prefix for instrumented methods.
     *
     * @return A new instance of this agent builder which does not use a native method prefix.
     */
    AgentBuilder disableNativeMethodPrefix();

    /**
     * <p>
     * Disables all implicit changes on a class file that Byte Buddy would apply for certain instrumentations. When
     * using this option, it is no longer possible to rebase a method, i.e. intercepted methods are fully replaced. Furthermore,
     * it is no longer possible to implicitly apply loaded type initializers for explicitly initializing the generated type.
     * </p>
     * <p>
     * This is equivalent to setting {@link InitializationStrategy.NoOp} and {@link TypeStrategy.Default#REDEFINE_FROZEN}
     * (unless it is configured as {@link TypeStrategy.Default#DECORATE} where this strategy is retained)
     * as well as configuring the underlying {@link ByteBuddy} instance to use a {@link net.bytebuddy.implementation.Implementation.Context.Disabled}.
     * Using this strategy also configures Byte Buddy to create frozen instrumented types and discards any explicit configuration.
     * </p>
     *
     * @return A new instance of this agent builder that does not apply any implicit changes to the received class file.
     */
    AgentBuilder disableClassFormatChanges();

    /**
     * <p>
     * Warms up the generated {@link ClassFileTransformer} to trigger class loading of classes used by the transformer
     * prior to its actual use. Ideally, warmup should include classes that cause a transformation and classes that
     * are ignored. Warming up can be especially useful when transforming classes on the boot path, where circularity
     * errors are more likely. At the same time, warming up might load classes that are expected to be unloaded
     * when this agent is installed.
     * </p>
     * <p>
     * <b>Important</b>: Warming up is applied just as a regular transformation and will also invoke the {@link Listener}.
     * This is done to avoid that listener classes can cause circularities. It is the users responsibility to suppress
     * such log output, if necessary.
     * </p>
     *
     * @param type The types to include in the warmup.
     * @return A new agent builder that considers the supplied classes in its warmup.
     */
    AgentBuilder warmUp(Class<?>... type);

    /**
     * <p>
     * Warms up the generated {@link ClassFileTransformer} to trigger class loading of classes used by the transformer
     * prior to its actual use. Ideally, warmup should include classes that cause a transformation and classes that
     * are ignored. Warming up can be especially useful when transforming classes on the boot path, where circularity
     * errors are more likely. At the same time, warming up might load classes that are expected to be unloaded
     * when this agent is installed.
     * </p>
     * <p>
     * <b>Important</b>: Warming up is applied just as a regular transformation and will also invoke the {@link Listener}.
     * This is done to avoid that listener classes can cause circularities. It is the users responsibility to suppress
     * such log output, if necessary.
     * </p>
     *
     * @param types The types to include in the warmup.
     * @return A new agent builder that considers the supplied classes in its warmup.
     */
    AgentBuilder warmUp(Collection<Class<?>> types);

    /**
     * Assures that all modules of the supplied types are read by the module of any instrumented type. If the current VM does not support
     * the Java module system, calling this method has no effect and this instance is returned.
     *
     * @param instrumentation The instrumentation instance that is used for adding a module read-dependency.
     * @param type            The types for which to assure their module-visibility from any instrumented class.
     * @return A new instance of this agent builder that assures the supplied types module visibility.
     * @see Listener.ModuleReadEdgeCompleting
     */
    AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, Class<?>... type);

    /**
     * Assures that all supplied modules are read by the module of any instrumented type.
     *
     * @param instrumentation The instrumentation instance that is used for adding a module read-dependency.
     * @param module          The modules for which to assure their module-visibility from any instrumented class.
     * @return A new instance of this agent builder that assures the supplied types module visibility.
     * @see Listener.ModuleReadEdgeCompleting
     */
    AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, JavaModule... module);

    /**
     * Assures that all supplied modules are read by the module of any instrumented type.
     *
     * @param instrumentation The instrumentation instance that is used for adding a module read-dependency.
     * @param modules         The modules for which to assure their module-visibility from any instrumented class.
     * @return A new instance of this agent builder that assures the supplied types module visibility.
     * @see Listener.ModuleReadEdgeCompleting
     */
    AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, Collection<? extends JavaModule> modules);

    /**
     * Assures that all modules of the supplied types are read by the module of any instrumented type and vice versa.
     * If the current VM does not support the Java module system, calling this method has no effect and this instance is returned.
     * Setting this option will also ensure that the instrumented type's package is opened to the target module, if applicable.
     *
     * @param instrumentation The instrumentation instance that is used for adding a module read-dependency.
     * @param type            The types for which to assure their module-visibility from and to any instrumented class.
     * @return A new instance of this agent builder that assures the supplied types module visibility.
     * @see Listener.ModuleReadEdgeCompleting
     */
    AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, Class<?>... type);

    /**
     * Assures that all supplied modules are read by the module of any instrumented type and vice versa.
     * Setting this option will also ensure that the instrumented type's package is opened to the target module.
     *
     * @param instrumentation The instrumentation instance that is used for adding a module read-dependency.
     * @param module          The modules for which to assure their module-visibility from and to any instrumented class.
     * @return A new instance of this agent builder that assures the supplied types module visibility.
     * @see Listener.ModuleReadEdgeCompleting
     */
    AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, JavaModule... module);

    /**
     * Assures that all supplied modules are read by the module of any instrumented type and vice versa.
     * Setting this option will also ensure that the instrumented type's package is opened to the target module.
     *
     * @param instrumentation The instrumentation instance that is used for adding a module read-dependency.
     * @param modules         The modules for which to assure their module-visibility from and to any instrumented class.
     * @return A new instance of this agent builder that assures the supplied types module visibility.
     * @see Listener.ModuleReadEdgeCompleting
     */
    AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, Collection<? extends JavaModule> modules);

    /**
     * <p>
     * Matches a type being loaded in order to apply the supplied {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s before loading this type.
     * If several matchers positively match a type only the latest registered matcher is considered for transformation.
     * </p>
     * <p>
     * If this matcher is chained with additional subsequent matchers, any matcher is executed in registration order with matchers that were registered
     * first being executed first. Doing so, later transformations can override transformations that are applied by this matcher. To avoid this, it is
     * possible to register this transformation as terminal via {@link Identified.Extendable#asTerminalTransformation()} where no subsequent matchers
     * are applied if this matcher matched a given type.
     * </p>
     * <p>
     * <b>Note</b>: When applying a matcher, regard the performance implications by {@link AgentBuilder#ignore(ElementMatcher)}. The former
     * matcher is applied first such that it makes sense to ignore name spaces that are irrelevant to instrumentation. If possible, it is
     * also recommended, to exclude class loaders such as for example the bootstrap class loader by using
     * {@link AgentBuilder#type(ElementMatcher, ElementMatcher)} instead.
     * </p>
     *
     * @param typeMatcher An {@link net.bytebuddy.matcher.ElementMatcher} that is applied on the type being loaded that
     *                    decides if the entailed {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s should
     *                    be applied for that type.
     * @return A definable that represents this agent builder which allows for the definition of one or several
     * {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s to be applied when the given {@code typeMatcher}
     * indicates a match.
     */
    Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher);

    /**
     * <p>
     * Matches a type being loaded in order to apply the supplied {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s before loading this type.
     * If several matchers positively match a type only the latest registered matcher is considered for transformation.
     * </p>
     * <p>
     * If this matcher is chained with additional subsequent matchers, any matcher is executed in registration order with matchers that were registered
     * first being executed first. Doing so, later transformations can override transformations that are applied by this matcher. To avoid this, it is
     * possible to register this transformation as terminal via {@link Identified.Extendable#asTerminalTransformation()} where no subsequent matchers
     * are applied if this matcher matched a given type.
     * </p>
     * <p>
     * <b>Note</b>: When applying a matcher, regard the performance implications by {@link AgentBuilder#ignore(ElementMatcher)}. The former
     * matcher is applied first such that it makes sense to ignore name spaces that are irrelevant to instrumentation. If possible, it
     * is also recommended, to exclude class loaders such as for example the bootstrap class loader.
     * </p>
     *
     * @param typeMatcher        An {@link net.bytebuddy.matcher.ElementMatcher} that is applied on the type being
     *                           loaded that decides if the entailed
     *                           {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s should be applied for
     *                           that type.
     * @param classLoaderMatcher An {@link net.bytebuddy.matcher.ElementMatcher} that is applied to the
     *                           {@link java.lang.ClassLoader} that is loading the type being loaded. This matcher
     *                           is always applied first where the type matcher is not applied in case that this
     *                           matcher does not indicate a match.
     * @return A definable that represents this agent builder which allows for the definition of one or several
     * {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s to be applied when both the given
     * {@code typeMatcher} and {@code classLoaderMatcher} indicate a match.
     */
    Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher);

    /**
     * <p>
     * Matches a type being loaded in order to apply the supplied {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s before loading this type.
     * If several matchers positively match a type only the latest registered matcher is considered for transformation.
     * </p>
     * <p>
     * If this matcher is chained with additional subsequent matchers, any matcher is executed in registration order with matchers that were registered
     * first being executed first. Doing so, later transformations can override transformations that are applied by this matcher. To avoid this, it is
     * possible to register this transformation as terminal via {@link Identified.Extendable#asTerminalTransformation()} where no subsequent matchers
     * are applied if this matcher matched a given type.
     * </p>
     * <p>
     * <b>Note</b>: When applying a matcher, regard the performance implications by {@link AgentBuilder#ignore(ElementMatcher)}. The former
     * matcher is applied first such that it makes sense to ignore name spaces that are irrelevant to instrumentation. If possible, it
     * is also recommended, to exclude class loaders such as for example the bootstrap class loader.
     * </p>
     *
     * @param typeMatcher        An {@link net.bytebuddy.matcher.ElementMatcher} that is applied on the type being
     *                           loaded that decides if the entailed
     *                           {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s should be applied for
     *                           that type.
     * @param classLoaderMatcher An {@link net.bytebuddy.matcher.ElementMatcher} that is applied to the
     *                           {@link java.lang.ClassLoader} that is loading the type being loaded. This matcher
     *                           is always applied second where the type matcher is not applied in case that this
     *                           matcher does not indicate a match.
     * @param moduleMatcher      An {@link net.bytebuddy.matcher.ElementMatcher} that is applied to the {@link JavaModule}
     *                           of the type being loaded. This matcher is always applied first where the class loader and
     *                           type matchers are not applied in case that this matcher does not indicate a match. On a JVM
     *                           that does not support the Java modules system, this matcher is not applied.
     * @return A definable that represents this agent builder which allows for the definition of one or several
     * {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s to be applied when both the given
     * {@code typeMatcher} and {@code classLoaderMatcher} indicate a match.
     */
    Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher);

    /**
     * <p>
     * Matches a type being loaded in order to apply the supplied {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s before loading this type.
     * If several matchers positively match a type only the latest registered matcher is considered for transformation.
     * </p>
     * <p>
     * If this matcher is chained with additional subsequent matchers, any matcher is executed in registration order with matchers that were registered
     * first being executed first. Doing so, later transformations can override transformations that are applied by this matcher. To avoid this, it is
     * possible to register this transformation as terminal via {@link Identified.Extendable#asTerminalTransformation()} where no subsequent matchers
     * are applied if this matcher matched a given type.
     * </p>
     * <p>
     * <b>Note</b>: When applying a matcher, regard the performance implications by {@link AgentBuilder#ignore(ElementMatcher)}. The former
     * matcher is applied first such that it makes sense to ignore name spaces that are irrelevant to instrumentation. If possible, it
     * is also recommended, to exclude class loaders such as for example the bootstrap class loader.
     * </p>
     *
     * @param matcher A matcher that decides if the entailed {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s should be
     *                applied for a type that is being loaded.
     * @return A definable that represents this agent builder which allows for the definition of one or several
     * {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s to be applied when the given {@code matcher}
     * indicates a match.
     */
    Identified.Narrowable type(RawMatcher matcher);

    /**
     * <p>
     * Excludes any type that is matched by the provided matcher from instrumentation and considers types by all {@link ClassLoader}s.
     * By default, Byte Buddy does not instrument synthetic types or types that are loaded by the bootstrap class loader.
     * </p>
     * <p>
     * When ignoring a type, any subsequently chained matcher is applied after this matcher in the order of their registration. Also, if
     * any matcher indicates that a type is to be ignored, none of the following chained matchers is executed.
     * </p>
     * <p>
     * <b>Note</b>: For performance reasons, it is recommended to always include a matcher that excludes as many namespaces
     * as possible. Byte Buddy can determine a type's name without parsing its class file and can therefore discard such
     * types with minimal overhead. When a different property of a type - such as for example its modifiers or its annotations
     * is accessed - Byte Buddy parses the class file lazily in order to allow for such a matching. Therefore, any exclusion
     * of a name should always be done as a first step and even if it does not influence the selection of what types are
     * matched. Without changing this property, the class file of every type is being parsed!
     * </p>
     * <p>
     * <b>Warning</b>: If a type is loaded during the instrumentation of the same type, this causes the original call site that loads the type
     * to remain unbound, causing a {@link LinkageError}. It is therefore important to not instrument types that may be loaded during the application
     * of a {@link Transformer}. For this reason, it is not recommended to instrument classes of the bootstrap class loader that Byte Buddy might
     * require for instrumenting a class or to instrument any of Byte Buddy's classes. If such instrumentation is desired, it is important to
     * assert for each class that they are not loaded during instrumentation.
     * </p>
     *
     * @param typeMatcher A matcher that identifies types that should not be instrumented.
     * @return A new instance of this agent builder that ignores all types that are matched by the provided matcher.
     * All previous matchers for ignored types are discarded.
     */
    Ignored ignore(ElementMatcher<? super TypeDescription> typeMatcher);

    /**
     * <p>
     * Excludes any type that is matched by the provided matcher and is loaded by a class loader matching the second matcher.
     * By default, Byte Buddy does not instrument synthetic types, types within a {@code net.bytebuddy.*} package or types that
     * are loaded by the bootstrap class loader.
     * </p>
     * <p>
     * When ignoring a type, any subsequently chained matcher is applied after this matcher in the order of their registration. Also, if
     * any matcher indicates that a type is to be ignored, none of the following chained matchers is executed.
     * </p>
     * <p>
     * <b>Note</b>: For performance reasons, it is recommended to always include a matcher that excludes as many namespaces
     * as possible. Byte Buddy can determine a type's name without parsing its class file and can therefore discard such
     * types with minimal overhead. When a different property of a type - such as for example its modifiers or its annotations
     * is accessed - Byte Buddy parses the class file lazily in order to allow for such a matching. Therefore, any exclusion
     * of a name should always be done as a first step and even if it does not influence the selection of what types are
     * matched. Without changing this property, the class file of every type is being parsed!
     * </p>
     * <p>
     * <b>Warning</b>: If a type is loaded during the instrumentation of the same type, this causes the original call site that loads the type
     * to remain unbound, causing a {@link LinkageError}. It is therefore important to not instrument types that may be loaded during the application
     * of a {@link Transformer}. For this reason, it is not recommended to instrument classes of the bootstrap class loader that Byte Buddy might
     * require for instrumenting a class or to instrument any of Byte Buddy's classes. If such instrumentation is desired, it is important to
     * assert for each class that they are not loaded during instrumentation.
     * </p>
     *
     * @param typeMatcher        A matcher that identifies types that should not be instrumented.
     * @param classLoaderMatcher A matcher that identifies a class loader that identifies classes that should not be instrumented.
     * @return A new instance of this agent builder that ignores all types that are matched by the provided matcher.
     * All previous matchers for ignored types are discarded.
     */
    Ignored ignore(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher);

    /**
     * <p>
     * Excludes any type that is matched by the provided matcher and is loaded by a class loader matching the second matcher.
     * By default, Byte Buddy does not instrument synthetic types, types within a {@code net.bytebuddy.*} package or types that
     * are loaded by the bootstrap class loader.
     * </p>
     * <p>
     * When ignoring a type, any subsequently chained matcher is applied after this matcher in the order of their registration. Also, if
     * any matcher indicates that a type is to be ignored, none of the following chained matchers is executed.
     * </p>
     * <p>
     * <b>Note</b>: For performance reasons, it is recommended to always include a matcher that excludes as many namespaces
     * as possible. Byte Buddy can determine a type's name without parsing its class file and can therefore discard such
     * types with minimal overhead. When a different property of a type - such as for example its modifiers or its annotations
     * is accessed - Byte Buddy parses the class file lazily in order to allow for such a matching. Therefore, any exclusion
     * of a name should always be done as a first step and even if it does not influence the selection of what types are
     * matched. Without changing this property, the class file of every type is being parsed!
     * </p>
     * <p>
     * <b>Warning</b>: If a type is loaded during the instrumentation of the same type, this causes the original call site that loads the type
     * to remain unbound, causing a {@link LinkageError}. It is therefore important to not instrument types that may be loaded during the application
     * of a {@link Transformer}. For this reason, it is not recommended to instrument classes of the bootstrap class loader that Byte Buddy might
     * require for instrumenting a class or to instrument any of Byte Buddy's classes. If such instrumentation is desired, it is important to
     * assert for each class that they are not loaded during instrumentation.
     * </p>
     *
     * @param typeMatcher        A matcher that identifies types that should not be instrumented.
     * @param classLoaderMatcher A matcher that identifies a class loader that identifies classes that should not be instrumented.
     * @param moduleMatcher      A matcher that identifies a module that identifies classes that should not be instrumented. On a JVM
     *                           that does not support the Java modules system, this matcher is not applied.
     * @return A new instance of this agent builder that ignores all types that are matched by the provided matcher.
     * All previous matchers for ignored types are discarded.
     */
    Ignored ignore(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher);

    /**
     * <p>
     * Excludes any type that is matched by the raw matcher provided to this method. By default, Byte Buddy does not
     * instrument synthetic types, types within a {@code net.bytebuddy.*} package or types that are loaded by the bootstrap class loader.
     * </p>
     * <p>
     * When ignoring a type, any subsequently chained matcher is applied after this matcher in the order of their registration. Also, if
     * any matcher indicates that a type is to be ignored, none of the following chained matchers is executed.
     * </p>
     * <p>
     * <b>Note</b>: For performance reasons, it is recommended to always include a matcher that excludes as many namespaces
     * as possible. Byte Buddy can determine a type's name without parsing its class file and can therefore discard such
     * types with minimal overhead. When a different property of a type - such as for example its modifiers or its annotations
     * is accessed - Byte Buddy parses the class file lazily in order to allow for such a matching. Therefore, any exclusion
     * of a name should always be done as a first step and even if it does not influence the selection of what types are
     * matched. Without changing this property, the class file of every type is being parsed!
     * </p>
     * <p>
     * <b>Warning</b>: If a type is loaded during the instrumentation of the same type, this causes the original call site that loads the type
     * to remain unbound, causing a {@link LinkageError}. It is therefore important to not instrument types that may be loaded during the application
     * of a {@link Transformer}. For this reason, it is not recommended to instrument classes of the bootstrap class loader that Byte Buddy might
     * require for instrumenting a class or to instrument any of Byte Buddy's classes. If such instrumentation is desired, it is important to
     * assert for each class that they are not loaded during instrumentation.
     * </p>
     *
     * @param rawMatcher A raw matcher that identifies types that should not be instrumented.
     * @return A new instance of this agent builder that ignores all types that are matched by the provided matcher.
     * All previous matchers for ignored types are discarded.
     */
    Ignored ignore(RawMatcher rawMatcher);

    /**
     * Creates a {@link ResettableClassFileTransformer} that implements the configuration of this
     * agent builder. When using a raw class file transformer, the {@link InstallationListener} callbacks are
     * not invoked and the set {@link RedefinitionStrategy} is not applied onto currently loaded classes.
     *
     * @return A class file transformer that implements the configuration of this agent builder.
     */
    ClassFileTransformer makeRaw();

    /**
     * <p>
     * Creates and installs a {@link ResettableClassFileTransformer} that implements the configuration of
     * this agent builder with a given {@link java.lang.instrument.Instrumentation}. If retransformation is enabled,
     * the installation also causes all loaded types to be retransformed.
     * </p>
     * <p>
     * In order to assure the correct handling of the {@link InstallationListener}, an uninstallation should be applied
     * via the {@link ResettableClassFileTransformer}'s {@code reset} methods.
     * </p>
     *
     * @param instrumentation The instrumentation on which this agent builder's configuration is to be installed.
     * @return The installed class file transformer.
     */
    ResettableClassFileTransformer installOn(Instrumentation instrumentation);

    /**
     * <p>
     * Creates and installs a {@link ResettableClassFileTransformer} that implements the configuration of
     * this agent builder with the Byte Buddy-agent which must be installed prior to calling this method. If retransformation
     * is enabled, the installation also causes all loaded types to be retransformed.
     * </p>
     * <p>
     * In order to assure the correct handling of the {@link InstallationListener}, an uninstallation should be applied
     * via the {@link ResettableClassFileTransformer}'s {@code reset} methods.
     * </p>
     *
     * @return The installed class file transformer.
     * @see AgentBuilder#installOn(Instrumentation)
     */
    ResettableClassFileTransformer installOnByteBuddyAgent();

    /**
     * <p>
     * Creates and installs a {@link ResettableClassFileTransformer} that implements the configuration of
     * this agent builder with a given {@link java.lang.instrument.Instrumentation}. If retransformation is enabled,
     * the installation also causes all loaded types to be retransformed which have changed compared to the previous
     * class file transformer that is provided as an argument. Without specification, {@link PatchMode#OVERLAP} is used.
     * </p>
     * <p>
     * In order to assure the correct handling of the {@link InstallationListener}, an uninstallation should be applied
     * via the {@link ResettableClassFileTransformer}'s {@code reset} methods.
     * </p>
     *
     * @param instrumentation      The instrumentation on which this agent builder's configuration is to be installed.
     * @param classFileTransformer The class file transformer that is being patched.
     * @return The installed class file transformer.
     */
    ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer);

    /**
     * <p>
     * Creates and installs a {@link ResettableClassFileTransformer} that implements the configuration of
     * this agent builder with a given {@link java.lang.instrument.Instrumentation}. If retransformation is enabled,
     * the installation also causes all loaded types to be retransformed which have changed compared to the previous
     * class file transformer that is provided as an argument. Without specification, {@link PatchMode#OVERLAP} is used.
     * </p>
     * <p>
     * In order to assure the correct handling of the {@link InstallationListener}, an uninstallation should be applied
     * via the {@link ResettableClassFileTransformer}'s {@code reset} methods.
     * </p>
     *
     * @param instrumentation      The instrumentation on which this agent builder's configuration is to be installed.
     * @param classFileTransformer The class file transformer that is being patched.
     * @param differentialMatcher  The differential matcher to decide what types need retransformation.
     * @return The installed class file transformer.
     */
    ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, RawMatcher differentialMatcher);

    /**
     * <p>
     * Creates and installs a {@link ResettableClassFileTransformer} that implements the configuration of
     * this agent builder with a given {@link java.lang.instrument.Instrumentation}. If retransformation is enabled,
     * the installation also causes all loaded types to be retransformed which have changed compared to the previous
     * class file transformer that is provided as an argument.
     * </p>
     * <p>
     * In order to assure the correct handling of the {@link InstallationListener}, an uninstallation should be applied
     * via the {@link ResettableClassFileTransformer}'s {@code reset} methods.
     * </p>
     *
     * @param instrumentation      The instrumentation on which this agent builder's configuration is to be installed.
     * @param classFileTransformer The class file transformer that is being patched.
     * @param patchMode            The patch mode to apply.
     * @return The installed class file transformer.
     */
    ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, PatchMode patchMode);

    /**
     * <p>
     * Creates and installs a {@link ResettableClassFileTransformer} that implements the configuration of
     * this agent builder with a given {@link java.lang.instrument.Instrumentation}. If retransformation is enabled,
     * the installation also causes all loaded types to be retransformed which have changed compared to the previous
     * class file transformer that is provided as an argument.
     * </p>
     * <p>
     * In order to assure the correct handling of the {@link InstallationListener}, an uninstallation should be applied
     * via the {@link ResettableClassFileTransformer}'s {@code reset} methods.
     * </p>
     *
     * @param instrumentation      The instrumentation on which this agent builder's configuration is to be installed.
     * @param classFileTransformer The class file transformer that is being patched.
     * @param differentialMatcher  The differential matcher to decide what types need retransformation.
     * @param patchMode            The patch mode to apply.
     * @return The installed class file transformer.
     */
    ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, RawMatcher differentialMatcher, PatchMode patchMode);

    /**
     * <p>
     * Creates and installs a {@link ResettableClassFileTransformer} that implements the configuration of
     * this agent builder with the Byte Buddy-agent which must be installed prior to calling this method. If retransformation
     * is enabled, the installation also causes all loaded types to be retransformed which have changed compared to the previous
     * class file transformer that is provided as an argument. Without specification, {@link PatchMode#OVERLAP} is used.
     * </p>
     * <p>
     * In order to assure the correct handling of the {@link InstallationListener}, an uninstallation should be applied
     * via the {@link ResettableClassFileTransformer}'s {@code reset} methods.
     * </p>
     *
     * @param classFileTransformer The class file transformer that is being patched.
     * @return The installed class file transformer.
     * @see AgentBuilder#patchOn(Instrumentation, ResettableClassFileTransformer)
     */
    ResettableClassFileTransformer patchOnByteBuddyAgent(ResettableClassFileTransformer classFileTransformer);

    /**
     * <p>
     * Creates and installs a {@link ResettableClassFileTransformer} that implements the configuration of
     * this agent builder with the Byte Buddy-agent which must be installed prior to calling this method. If retransformation
     * is enabled, the installation also causes all loaded types to be retransformed which have changed compared to the previous
     * class file transformer that is provided as an argument.
     * </p>
     * <p>
     * In order to assure the correct handling of the {@link InstallationListener}, an uninstallation should be applied
     * via the {@link ResettableClassFileTransformer}'s {@code reset} methods.
     * </p>
     *
     * @param classFileTransformer The class file transformer that is being patched.
     * @param patchMode            The patch mode to apply.
     * @return The installed class file transformer.
     * @see AgentBuilder#patchOn(Instrumentation, ResettableClassFileTransformer, PatchMode)
     */
    ResettableClassFileTransformer patchOnByteBuddyAgent(ResettableClassFileTransformer classFileTransformer, PatchMode patchMode);

    /**
     * An abstraction for extending a matcher.
     *
     * @param <T> The type that is produced by chaining a matcher.
     */
    interface Matchable<T extends Matchable<T>> {

        /**
         * Defines a matching that is positive if both the previous matcher and the supplied matcher are matched. When matching a
         * type, class loaders are not considered.
         *
         * @param typeMatcher A matcher for the type being matched.
         * @return A chained matcher.
         */
        T and(ElementMatcher<? super TypeDescription> typeMatcher);

        /**
         * Defines a matching that is positive if both the previous matcher and the supplied matcher are matched.
         *
         * @param typeMatcher        A matcher for the type being matched.
         * @param classLoaderMatcher A matcher for the type's class loader.
         * @return A chained matcher.
         */
        T and(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher);

        /**
         * Defines a matching that is positive if both the previous matcher and the supplied matcher are matched.
         *
         * @param typeMatcher        A matcher for the type being matched.
         * @param classLoaderMatcher A matcher for the type's class loader.
         * @param moduleMatcher      A matcher for the type's module. On a JVM that does not support modules, the Java module is represented by {@code null}.
         * @return A chained matcher.
         */
        T and(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher);

        /**
         * Defines a matching that is positive if both the previous matcher and the supplied matcher are matched.
         *
         * @param rawMatcher A raw matcher for the type being matched.
         * @return A chained matcher.
         */
        T and(RawMatcher rawMatcher);

        /**
         * Defines a matching that is positive if the previous matcher or the supplied matcher are matched. When matching a
         * type, the class loader is not considered.
         *
         * @param typeMatcher A matcher for the type being matched.
         * @return A chained matcher.
         */
        T or(ElementMatcher<? super TypeDescription> typeMatcher);

        /**
         * Defines a matching that is positive if the previous matcher or the supplied matcher are matched.
         *
         * @param typeMatcher        A matcher for the type being matched.
         * @param classLoaderMatcher A matcher for the type's class loader.
         * @return A chained matcher.
         */
        T or(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher);

        /**
         * Defines a matching that is positive if the previous matcher or the supplied matcher are matched.
         *
         * @param typeMatcher        A matcher for the type being matched.
         * @param classLoaderMatcher A matcher for the type's class loader.
         * @param moduleMatcher      A matcher for the type's module. On a JVM that does not support modules, the Java module is represented by {@code null}.
         * @return A chained matcher.
         */
        T or(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher);

        /**
         * Defines a matching that is positive if the previous matcher or the supplied matcher are matched.
         *
         * @param rawMatcher A raw matcher for the type being matched.
         * @return A chained matcher.
         */
        T or(RawMatcher rawMatcher);
    }

    /**
     * Allows to further specify ignored types.
     */
    interface Ignored extends Matchable<Ignored>, AgentBuilder {
        /* this is merely a unionizing interface that does not declare methods */
    }

    /**
     * An agent builder configuration that allows the registration of listeners to the redefinition process.
     */
    interface RedefinitionListenable extends AgentBuilder {

        /**
         * <p>
         * A redefinition listener is invoked before each batch of type redefinitions and on every error as well as
         * after the redefinition was completed. A redefinition listener can be used for debugging or logging purposes
         * and to apply actions between each batch, e.g. to pause or wait in order to avoid rendering the current VM
         * non-responsive if a lot of classes are redefined.
         * </p>
         * <p>
         * Adding several listeners does not replace previous listeners but applies them in the registration order.
         * </p>
         *
         * @param redefinitionListener The listener to register.
         * @return A new instance of this agent builder which notifies the specified listener upon type redefinitions.
         */
        RedefinitionListenable with(RedefinitionStrategy.Listener redefinitionListener);

        /**
         * Specifies resubmission for given unloaded types or types that fail upon an exception during instrumentation.
         *
         * @param resubmissionScheduler The resubmission scheduler to use.
         * @return A new builder to determine what types should be resubmitted given the supplied resubmission scheduler.
         */
        WithoutResubmissionSpecification withResubmission(RedefinitionStrategy.ResubmissionScheduler resubmissionScheduler);

        /**
         * A matcher that determines if types should be resubmitted if it is not yet loaded and if an exception is raised.
         */
        interface ResubmissionOnErrorMatcher {

            /**
             * Returns {@code true} if a type should be resubmitted if it is not yet loaded and an exception occurs during instrumentation.
             *
             * @param throwable   The exception being raised.
             * @param typeName    The name of the instrumented type.
             * @param classLoader The class loader of the instrumented type or {@code null} if the type is loaded by the bootstrap class loader.
             * @param module      The module of the instrumented type or {@code null} if the current VM does not support modules.
             * @return {@code true} if the type should be resubmitted.
             */
            boolean matches(Throwable throwable, String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module);

            /**
             * A trivial matcher for resubmission upon an exception.
             */
            enum Trivial implements ResubmissionOnErrorMatcher {

                /**
                 * Always matches a type.
                 */
                MATCHING(true),
                /**
                 * Never matches a type.
                 */
                NON_MATCHING(false);

                /**
                 * {@code true} if this matcher is matching.
                 */
                private final boolean matching;

                /**
                 * Creates a new trivial matcher for a resubmission upon an exception.
                 *
                 * @param matching {@code true} if this matcher is matching.
                 */
                Trivial(boolean matching) {
                    this.matching = matching;
                }

                public boolean matches(Throwable throwable, String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A matcher for resubmission upon an error that matches both of the supplied delegate matchers.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Conjunction implements ResubmissionOnErrorMatcher {

                /**
                 * The represented matchers in their application order.
                 */
                private final List<ResubmissionOnErrorMatcher> matchers;

                /**
                 * Creates a new conjunction for a resubmission matcher upon an error.
                 *
                 * @param matcher The represented matchers in their application order.
                 */
                public Conjunction(ResubmissionOnErrorMatcher... matcher) {
                    this(Arrays.asList(matcher));
                }

                /**
                 * Creates a new conjunction for a resubmission matcher upon an error.
                 *
                 * @param matchers The represented matchers in their application order.
                 */
                public Conjunction(List<? extends ResubmissionOnErrorMatcher> matchers) {
                    this.matchers = new ArrayList<ResubmissionOnErrorMatcher>(matchers.size());
                    for (ResubmissionOnErrorMatcher matcher : matchers) {
                        if (matcher instanceof Conjunction) {
                            this.matchers.addAll(((Conjunction) matcher).matchers);
                        } else if (matcher != Trivial.MATCHING) {
                            this.matchers.add(matcher);
                        }
                    }
                }

                public boolean matches(Throwable throwable, String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A matcher for resubmission upon an error that matches either of the supplied delegate matchers.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Disjunction implements ResubmissionOnErrorMatcher {

                /**
                 * The represented matchers in their application order.
                 */
                private final List<ResubmissionOnErrorMatcher> matchers;

                /**
                 * Creates a new disjunction for a resubmission matcher upon an error.
                 *
                 * @param matcher The represented matchers in their application order.
                 */
                public Disjunction(ResubmissionOnErrorMatcher... matcher) {
                    this(Arrays.asList(matcher));
                }

                /**
                 * Creates a new conjunction for a resubmission matcher upon an error.
                 *
                 * @param matchers The represented matchers in their application order.
                 */
                public Disjunction(List<? extends ResubmissionOnErrorMatcher> matchers) {
                    this.matchers = new ArrayList<ResubmissionOnErrorMatcher>(matchers.size());
                    for (ResubmissionOnErrorMatcher matcher : matchers) {
                        if (matcher instanceof Disjunction) {
                            this.matchers.addAll(((Disjunction) matcher).matchers);
                        } else if (matcher != Trivial.NON_MATCHING) {
                            this.matchers.add(matcher);
                        }
                    }
                }

                public boolean matches(Throwable throwable, String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A matcher for resubmission upon error that uses element matchers for each argument to determine a resubmission.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForElementMatchers implements ResubmissionOnErrorMatcher {

                /**
                 * The matcher to use for the exception that was caused.
                 */
                private final ElementMatcher<? super Throwable> exceptionMatcher;

                /**
                 * The matcher to use for the instrumented type's name.
                 */
                private final ElementMatcher<String> typeNameMatcher;

                /**
                 * The matcher to use for the instrumented type's class loader.
                 */
                private final ElementMatcher<? super ClassLoader> classLoaderMatcher;

                /**
                 * The matcher to use for the instrumented type's module.
                 */
                private final ElementMatcher<? super JavaModule> moduleMatcher;

                /**
                 * Creates a new matcher for resubmission upon an exception that is using element matchers.
                 *
                 * @param exceptionMatcher   The matcher to use for the exception that was caused.
                 * @param typeNameMatcher    The matcher to use for the instrumented type's name.
                 * @param classLoaderMatcher The matcher to use for the instrumented type's class loader.
                 * @param moduleMatcher      The matcher to use for the instrumented type's module.
                 */
                public ForElementMatchers(ElementMatcher<? super Throwable> exceptionMatcher, ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                    this.exceptionMatcher = exceptionMatcher;
                    this.typeNameMatcher = typeNameMatcher;
                    this.classLoaderMatcher = classLoaderMatcher;
                    this.moduleMatcher = moduleMatcher;
                }

                public boolean matches(Throwable throwable, String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A matcher that determines if types should be resubmitted if it is not yet loaded.
         */
        interface ResubmissionImmediateMatcher {

            /**
             * Returns {@code true} if a type should be resubmitted if it is not yet loaded.
             *
             * @param typeName    The name of the instrumented type.
             * @param classLoader The class loader of the instrumented type or {@code null} if the type is loaded by the bootstrap class loader.
             * @param module      The module of the instrumented type or {@code null} if the current VM does not support modules.
             * @return {@code true} if the type should be resubmitted.
             */
            boolean matches(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module);

            /**
             * A trivial matcher for immediate resubmission.
             */
            enum Trivial implements ResubmissionImmediateMatcher {

                /**
                 * Always matches a type.
                 */
                MATCHING(true),
                /**
                 * Never matches a type.
                 */
                NON_MATCHING(false);

                /**
                 * {@code true} if this matcher is matching.
                 */
                private final boolean matching;

                /**
                 * Creates a new trivial matcher for immediate resubmission.
                 *
                 * @param matching {@code true} if this matcher is matching.
                 */
                Trivial(boolean matching) {
                    this.matching = matching;
                }

                public boolean matches(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A matcher for immediate resubmission that matches both of the supplied delegate matchers.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Conjunction implements ResubmissionImmediateMatcher {

                /**
                 * The matchers in their application order.
                 */
                private final List<ResubmissionImmediateMatcher> matchers;

                /**
                 * Creates a new conjunction for an immediate resubmission matcher.
                 *
                 * @param matcher The matchers in their application order.
                 */
                public Conjunction(ResubmissionImmediateMatcher... matcher) {
                    this(Arrays.asList(matcher));
                }

                /**
                 * Creates a new conjunction for an immediate resubmission matcher.
                 *
                 * @param matchers The matchers in their application order.
                 */
                public Conjunction(List<? extends ResubmissionImmediateMatcher> matchers) {
                    this.matchers = new ArrayList<ResubmissionImmediateMatcher>(matchers.size());
                    for (ResubmissionImmediateMatcher matcher : matchers) {
                        if (matcher instanceof Conjunction) {
                            this.matchers.addAll(((Conjunction) matcher).matchers);
                        } else if (matcher != Trivial.NON_MATCHING) {
                            this.matchers.add(matcher);
                        }
                    }
                }

                public boolean matches(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A matcher for immediate resubmission that matches either of the supplied delegate matchers.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Disjunction implements ResubmissionImmediateMatcher {

                /**
                 * The matchers in their application order.
                 */
                private final List<ResubmissionImmediateMatcher> matchers;

                /**
                 * Creates a new conjunction for an immediate resubmission matcher.
                 *
                 * @param matcher The matchers in their application order.
                 */
                public Disjunction(ResubmissionImmediateMatcher... matcher) {
                    this(Arrays.asList(matcher));
                }

                /**
                 * Creates a new disjunction for an immediate resubmission matcher.
                 *
                 * @param matchers The matchers in their application order.
                 */
                public Disjunction(List<? extends ResubmissionImmediateMatcher> matchers) {
                    this.matchers = new ArrayList<ResubmissionImmediateMatcher>(matchers.size());
                    for (ResubmissionImmediateMatcher matcher : matchers) {
                        if (matcher instanceof Disjunction) {
                            this.matchers.addAll(((Disjunction) matcher).matchers);
                        } else if (matcher != Trivial.NON_MATCHING) {
                            this.matchers.add(matcher);
                        }
                    }
                }

                public boolean matches(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A matcher for immediate resubmission that uses element matchers for each argument to determine a resubmission.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForElementMatchers implements ResubmissionImmediateMatcher {

                /**
                 * The matcher to use for the instrumented type's name.
                 */
                private final ElementMatcher<String> typeNameMatcher;

                /**
                 * The matcher to use for the instrumented type's class loader.
                 */
                private final ElementMatcher<? super ClassLoader> classLoaderMatcher;

                /**
                 * The matcher to use for the instrumented type's module.
                 */
                private final ElementMatcher<? super JavaModule> moduleMatcher;

                /**
                 * Creates a new matcher for immediate resubmission that is using element matchers.
                 *
                 * @param typeNameMatcher    The matcher to use for the instrumented type's name.
                 * @param classLoaderMatcher The matcher to use for the instrumented type's class loader.
                 * @param moduleMatcher      The matcher to use for the instrumented type's module.
                 */
                public ForElementMatchers(ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                    this.typeNameMatcher = typeNameMatcher;
                    this.classLoaderMatcher = classLoaderMatcher;
                    this.moduleMatcher = moduleMatcher;
                }

                public boolean matches(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * An {@link AgentBuilder} specification that requires a resubmission specification.
         */
        interface WithoutResubmissionSpecification {

            /**
             * Specifies that transformations of unloaded types that yield an error are resubmitted as transformation of the
             * loaded type.
             *
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitOnError();

            /**
             * Specifies that transformations of unloaded types that yield an error are resubmitted as transformation of the
             * loaded type, given that the specified matcher matches the type in question.
             *
             * @param exceptionMatcher Determines if a type should be resubmitted upon a given exception.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitOnError(ElementMatcher<? super Throwable> exceptionMatcher);

            /**
             * Specifies that transformations of unloaded types that yield an error are resubmitted as transformation of the
             * loaded type, given that the specified matchers match the type in question.
             *
             * @param exceptionMatcher Determines if a type should be resubmitted upon a given exception.
             * @param typeNameMatcher  Determines if a type should be resubmitted if the type has a given name.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitOnError(ElementMatcher<? super Throwable> exceptionMatcher, ElementMatcher<String> typeNameMatcher);

            /**
             * Specifies that transformations of unloaded types that yield an error are resubmitted as transformation of the
             * loaded type, given that the specified matchers match the type in question.
             *
             * @param exceptionMatcher   Determines if a type should be resubmitted upon a given exception.
             * @param typeNameMatcher    Determines if a type should be resubmitted if the type has a given name.
             * @param classLoaderMatcher Determines if a type should be resubmitted upon being loaded by a given class loader.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitOnError(ElementMatcher<? super Throwable> exceptionMatcher, ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher);

            /**
             * Specifies that transformations of unloaded types that yield an error are resubmitted as transformation of the
             * loaded type, given that the specified matchers match the type in question.
             *
             * @param exceptionMatcher   Determines if a type should be resubmitted upon a given exception.
             * @param typeNameMatcher    Determines if a type should be resubmitted if the type has a given name.
             * @param classLoaderMatcher Determines if a type should be resubmitted upon being loaded by a given class loader.
             * @param moduleMatcher      Determines if a type should be resubmitted upon a given Java module.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitOnError(ElementMatcher<? super Throwable> exceptionMatcher, ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher);

            /**
             * Specifies that transformations of unloaded types that yield an error are resubmitted as transformation of the
             * loaded type, given that the specified matcher matches the type in question.
             *
             * @param matcher Determines if a type should be resubmitted.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitOnError(ResubmissionOnErrorMatcher matcher);

            /**
             * Specifies that transformations of unloaded types should not be transformed when they are loaded for the first
             * time but should rather be resubmitted after they are loaded.
             *
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitImmediate();

            /**
             * Specifies that transformations of unloaded types should not be transformed when they are loaded for the first
             * time but should rather be resubmitted after they are loaded.
             *
             * @param typeNameMatcher Determines if a type should be resubmitted if the type has a given name.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitImmediate(ElementMatcher<String> typeNameMatcher);

            /**
             * Specifies that transformations of unloaded types should not be transformed when they are loaded for the first
             * time but should rather be resubmitted after they are loaded.
             *
             * @param typeNameMatcher    Determines if a type should be resubmitted if the type has a given name.
             * @param classLoaderMatcher Determines if a type should be resubmitted upon being loaded by a given class loader.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitImmediate(ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher);

            /**
             * Specifies that transformations of unloaded types should not be transformed when they are loaded for the first
             * time but should rather be resubmitted after they are loaded.
             *
             * @param typeNameMatcher    Determines if a type should be resubmitted if the type has a given name.
             * @param classLoaderMatcher Determines if a type should be resubmitted upon being loaded by a given class loader.
             * @param moduleMatcher      Determines if a type should be resubmitted upon a given Java module.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitImmediate(ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher);

            /**
             * Specifies that transformations of unloaded types should not be transformed when they are loaded for the first
             * time but should rather be resubmitted after they are loaded.
             *
             * @param matcher Determines if a type should be resubmitted.
             * @return A new agent builder that allows for further resubmission specifications.
             */
            WithResubmissionSpecification resubmitImmediate(ResubmissionImmediateMatcher matcher);
        }

        /**
         * A complete but extendable resubmission specification.
         */
        interface WithResubmissionSpecification extends WithoutResubmissionSpecification, AgentBuilder {
            /* union type */
        }

        /**
         * An agent builder configuration strategy that allows the definition of a discovery strategy.
         */
        interface WithImplicitDiscoveryStrategy extends RedefinitionListenable {

            /**
             * Limits the redefinition attempt to the specified types.
             *
             * @param type The types to consider for redefinition.
             * @return A new instance of this agent builder which only considers the supplied types for redefinition.
             */
            RedefinitionListenable redefineOnly(Class<?>... type);

            /**
             * A discovery strategy is responsible for locating loaded types that should be considered for redefinition.
             *
             * @param redefinitionDiscoveryStrategy The redefinition discovery strategy to use.
             * @return A new instance of this agent builder which makes use of the specified discovery strategy.
             */
            RedefinitionListenable with(RedefinitionStrategy.DiscoveryStrategy redefinitionDiscoveryStrategy);
        }

        /**
         * An agent builder configuration that allows the configuration of a batching strategy.
         */
        interface WithoutBatchStrategy extends WithImplicitDiscoveryStrategy {

            /**
             * A batch allocator is responsible for diving a redefining of existing types into several chunks. This allows
             * to narrow down errors for the redefining of specific types or to apply a {@link RedefinitionStrategy.Listener}
             * action between chunks.
             *
             * @param redefinitionBatchAllocator The batch allocator to use.
             * @return A new instance of this agent builder which makes use of the specified batch allocator.
             */
            WithImplicitDiscoveryStrategy with(RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator);
        }
    }

    /**
     * Describes an {@link net.bytebuddy.agent.builder.AgentBuilder} which was handed a matcher for identifying
     * types to instrumented in order to supply one or several
     * {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s.
     */
    interface Identified {

        /**
         * Applies the given transformer for the already supplied matcher.
         *
         * @param transformer The transformer to apply.
         * @return A new instance of this agent builder with the transformer being applied when the previously supplied matcher
         * identified a type for instrumentation which also allows for the registration of subsequent transformers.
         */
        Extendable transform(Transformer transformer);

        /**
         * Allows to specify a type matcher for a type to instrument.
         */
        interface Narrowable extends Matchable<Narrowable>, Identified {
            /* this is merely a unionizing interface that does not declare methods */
        }

        /**
         * This interface is used to allow for optionally providing several
         * {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer} to applied when a matcher identifies a type
         * to be instrumented. Any subsequent transformers are applied in the order they are registered.
         */
        interface Extendable extends AgentBuilder, Identified {

            /**
             * Applies the previously defined transformation as terminal such that no subsequent transformers are applied even
             * if their matchers would include the type that was matched for applying this transformer. If this option is not set,
             * subsequent transformations are applied after this transformation such that it is possible that they override non-additive
             * type transformations.
             *
             * @return A new agent builder that applies the previously configured transformer terminally.
             */
            AgentBuilder asTerminalTransformation();
        }
    }

    /**
     * A matcher that allows to determine if a {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}
     * should be applied during the execution of a {@link java.lang.instrument.ClassFileTransformer} that was
     * generated by an {@link net.bytebuddy.agent.builder.AgentBuilder}.
     */
    interface RawMatcher {

        /**
         * Decides if the given {@code typeDescription} should be instrumented with the entailed
         * {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s.
         *
         * @param typeDescription     A description of the type to be instrumented.
         * @param classLoader         The class loader of the instrumented type. Might be {@code null} if this class
         *                            loader represents the bootstrap class loader.
         * @param module              The transformed type's module or {@code null} if the current VM does not support modules.
         * @param classBeingRedefined The class being redefined which is only not {@code null} if a retransformation
         *                            is applied.
         * @param protectionDomain    The protection domain of the type being transformed or {@code null} if none is available.
         * @return {@code true} if the entailed {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s should
         * be applied for the given {@code typeDescription}.
         */
        boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain);

        /**
         * A matcher that always or never matches a type.
         */
        enum Trivial implements RawMatcher {

            /**
             * Always matches a type.
             */
            MATCHING(true),
            /**
             * Never matches a type.
             */
            NON_MATCHING(false);

            /**
             * {@code true} if this matcher always matches a type.
             */
            private final boolean matches;

            /**
             * Creates a new trivial raw matcher.
             *
             * @param matches {@code true} if this matcher always matches a type.
             */
            Trivial(boolean matches) {
                this.matches = matches;
            }

            public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A raw matcher indicating the state of a type's class loading.
         */
        enum ForLoadState implements RawMatcher {

            /**
             * Indicates that a type was already loaded.
             */
            LOADED(false),
            /**
             * Indicates that a type was not yet loaded.
             */
            UNLOADED(true);

            /**
             * {@code true} if a type is expected to be unloaded..
             */
            private final boolean unloaded;

            /**
             * Creates a new load state matcher.
             *
             * @param unloaded {@code true} if a type is expected to be unloaded..
             */
            ForLoadState(boolean unloaded) {
                this.unloaded = unloaded;
            }

            public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * Only matches loaded types that can be fully resolved. Types with missing dependencies might not be
         * resolvable and can therefore trigger errors during redefinition.
         */
        enum ForResolvableTypes implements RawMatcher {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RawMatcher inverted() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A conjunction of two raw matchers.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Conjunction implements RawMatcher {

            /**
             * The matchers to apply in their application order.
             */
            private final List<RawMatcher> matchers;

            /**
             * Creates a new conjunction of two raw matchers.
             *
             * @param matcher The matchers to apply in their application order.
             */
            protected Conjunction(RawMatcher... matcher) {
                this(Arrays.asList(matcher));
            }

            /**
             * Creates a new conjunction of two raw matchers.
             *
             * @param matchers The matchers to apply in their application order.
             */
            protected Conjunction(List<? extends RawMatcher> matchers) {
                this.matchers = new ArrayList<RawMatcher>(matchers.size());
                for (RawMatcher matcher : matchers) {
                    if (matcher instanceof Conjunction) {
                        this.matchers.addAll(((Conjunction) matcher).matchers);
                    } else if (matcher != Trivial.MATCHING) {
                        this.matchers.add(matcher);
                    }
                }
            }

            public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A disjunction of two raw matchers.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Disjunction implements RawMatcher {

            /**
             * The matchers to apply in their application order.
             */
            private final List<RawMatcher> matchers;

            /**
             * Creates a new conjunction of two raw matchers.
             *
             * @param matcher The matchers to apply in their application order.
             */
            protected Disjunction(RawMatcher... matcher) {
                this(Arrays.asList(matcher));
            }

            /**
             * Creates a new conjunction of two raw matchers.
             *
             * @param matchers The matchers to apply in their application order.
             */
            protected Disjunction(List<? extends RawMatcher> matchers) {
                this.matchers = new ArrayList<RawMatcher>(matchers.size());
                for (RawMatcher matcher : matchers) {
                    if (matcher instanceof Disjunction) {
                        this.matchers.addAll(((Disjunction) matcher).matchers);
                    } else if (matcher != Trivial.NON_MATCHING) {
                        this.matchers.add(matcher);
                    }
                }
            }

            public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A raw matcher that inverts a raw matcher's result.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Inversion implements RawMatcher {

            /**
             * The matcher to invert.
             */
            private final RawMatcher matcher;

            /**
             * Creates a raw matcher that inverts its result.
             *
             * @param matcher The matcher to invert.
             */
            public Inversion(RawMatcher matcher) {
                this.matcher = matcher;
            }

            public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A raw matcher implementation that checks a {@link TypeDescription}
         * and its {@link java.lang.ClassLoader} against two suitable matchers in order to determine if the matched
         * type should be instrumented.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ForElementMatchers implements RawMatcher {

            /**
             * The type matcher to apply to a {@link TypeDescription}.
             */
            private final ElementMatcher<? super TypeDescription> typeMatcher;

            /**
             * The class loader matcher to apply to a {@link java.lang.ClassLoader}.
             */
            private final ElementMatcher<? super ClassLoader> classLoaderMatcher;

            /**
             * A module matcher to apply to a {@code java.lang.Module}.
             */
            private final ElementMatcher<? super JavaModule> moduleMatcher;

            /**
             * Creates a new {@link net.bytebuddy.agent.builder.AgentBuilder.RawMatcher} that only matches the
             * supplied {@link TypeDescription} against a supplied matcher.
             *
             * @param typeMatcher The type matcher to apply to a {@link TypeDescription}.
             */
            public ForElementMatchers(ElementMatcher<? super TypeDescription> typeMatcher) {
                this(typeMatcher, any());
            }

            /**
             * Creates a new {@link net.bytebuddy.agent.builder.AgentBuilder.RawMatcher} that only matches the
             * supplied {@link TypeDescription} and its {@link java.lang.ClassLoader} against two matcher in order
             * to decided if an instrumentation should be conducted.
             *
             * @param typeMatcher        The type matcher to apply to a {@link TypeDescription}.
             * @param classLoaderMatcher The class loader matcher to apply to a {@link java.lang.ClassLoader}.
             */
            public ForElementMatchers(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher) {
                this(typeMatcher, classLoaderMatcher, any());
            }

            /**
             * Creates a new {@link net.bytebuddy.agent.builder.AgentBuilder.RawMatcher} that only matches the
             * supplied {@link TypeDescription}, its {@link java.lang.ClassLoader} and module against element
             * suitable matchers.
             *
             * @param typeMatcher        The type matcher to apply to a {@link TypeDescription}.
             * @param classLoaderMatcher The class loader matcher to apply to a {@link java.lang.ClassLoader}.
             * @param moduleMatcher      A module matcher to apply to a {@code java.lang.Module}.
             */
            public ForElementMatchers(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                this.typeMatcher = typeMatcher;
                this.classLoaderMatcher = classLoaderMatcher;
                this.moduleMatcher = moduleMatcher;
            }

            public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A listener that is informed about events that occur during an instrumentation process.
     */
    interface Listener {

        /**
         * Indicates that a transformed type is loaded.
         */
        boolean LOADED = true;

        /**
         * Invoked upon a type being supplied to a transformer.
         *
         * @param typeName    The binary name of the instrumented type.
         * @param classLoader The class loader which is loading this type or {@code null} if loaded by the boots loader.
         * @param module      The instrumented type's module or {@code null} if the current VM does not support modules.
         * @param loaded      {@code true} if the type is already loaded.
         */
        void onDiscovery(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded);

        /**
         * Invoked prior to a successful transformation being applied.
         *
         * @param typeDescription The type that is being transformed.
         * @param classLoader     The class loader which is loading this type or {@code null} if loaded by the boots loader.
         * @param module          The transformed type's module or {@code null} if the current VM does not support modules.
         * @param loaded          {@code true} if the type is already loaded.
         * @param dynamicType     The dynamic type that was created.
         */
        void onTransformation(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, DynamicType dynamicType);

        /**
         * Invoked when a type is not transformed but ignored.
         *
         * @param typeDescription The type being ignored for transformation.
         * @param classLoader     The class loader which is loading this type or {@code null} if loaded by the boots loader.
         * @param module          The ignored type's module or {@code null} if the current VM does not support modules.
         * @param loaded          {@code true} if the type is already loaded.
         */
        void onIgnored(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded);

        /**
         * Invoked when an error has occurred during transformation.
         *
         * @param typeName    The binary name of the instrumented type.
         * @param classLoader The class loader which is loading this type or {@code null} if loaded by the boots loader.
         * @param module      The instrumented type's module or {@code null} if the current VM does not support modules.
         * @param loaded      {@code true} if the type is already loaded.
         * @param throwable   The occurred error.
         */
        void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable);

        /**
         * Invoked after a class was attempted to be loaded, independently of its treatment.
         *
         * @param typeName    The binary name of the instrumented type.
         * @param classLoader The class loader which is loading this type or {@code null} if loaded by the boots loader.
         * @param module      The instrumented type's module or {@code null} if the current VM does not support modules.
         * @param loaded      {@code true} if the type is already loaded.
         */
        void onComplete(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded);

        /**
         * A no-op implementation of a {@link net.bytebuddy.agent.builder.AgentBuilder.Listener}.
         */
        enum NoOp implements Listener {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public void onDiscovery(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onTransformation(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, DynamicType dynamicType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onIgnored(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onComplete(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An adapter for a listener where all methods are implemented as non-operational.
         */
        abstract class Adapter implements Listener {

            public void onDiscovery(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onTransformation(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, DynamicType dynamicType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onIgnored(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onComplete(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A listener that writes events to a {@link PrintStream}. This listener prints a line per event, including the event type and
         * the name of the type in question.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class StreamWriting implements Listener {

            /**
             * The prefix that is appended to all written messages.
             */
            protected static final String PREFIX = "[Byte Buddy]";

            /**
             * The print stream written to.
             */
            private final PrintStream printStream;

            /**
             * Creates a new stream writing listener.
             *
             * @param printStream The print stream written to.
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

            public void onDiscovery(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onTransformation(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, DynamicType dynamicType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onIgnored(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onComplete(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A listener that filters types with a given name from being logged.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Filtering implements Listener {

            /**
             * The matcher to decide upon a type should be logged.
             */
            private final ElementMatcher<? super String> matcher;

            /**
             * The delegate listener.
             */
            private final Listener delegate;

            /**
             * Creates a new filtering listener.
             *
             * @param matcher  The matcher to decide upon a type should be logged.
             * @param delegate The delegate listener.
             */
            public Filtering(ElementMatcher<? super String> matcher, Listener delegate) {
                this.matcher = matcher;
                this.delegate = delegate;
            }

            public void onDiscovery(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onTransformation(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, DynamicType dynamicType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onIgnored(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onComplete(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A listener that only delegates events if they are successful or failed transformations.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class WithTransformationsOnly extends Adapter {

            /**
             * The delegate listener.
             */
            private final Listener delegate;

            /**
             * Creates a new listener that only delegates events if they are successful or failed transformations.
             *
             * @param delegate The delegate listener.
             */
            public WithTransformationsOnly(Listener delegate) {
                this.delegate = delegate;
            }

            @Override
            public void onTransformation(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, DynamicType dynamicType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A listener that only delegates events if they are failed transformations.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class WithErrorsOnly extends Adapter {

            /**
             * The delegate listener.
             */
            private final Listener delegate;

            /**
             * Creates a new listener that only delegates events if they are failed transformations.
             *
             * @param delegate The delegate listener.
             */
            public WithErrorsOnly(Listener delegate) {
                this.delegate = delegate;
            }

            @Override
            public void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A listener that adds read-edges to any module of an instrumented class upon its transformation and opens the class's package to the module.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ModuleReadEdgeCompleting extends Adapter {

            /**
             * The instrumentation instance used for adding read edges.
             */
            private final Instrumentation instrumentation;

            /**
             * {@code true} if the listener should also add a read-edge from the supplied modules to the instrumented type's module.
             * This will also ensure that the package of the instrumented type is exported to the target module.
             */
            private final boolean addTargetEdge;

            /**
             * The modules to add as a read edge to any transformed class's module.
             */
            private final Set<? extends JavaModule> modules;

            /**
             * Creates a new module read-edge completing listener.
             *
             * @param instrumentation The instrumentation instance used for adding read edges.
             * @param addTargetEdge   {@code true} if the listener should also add a read-edge from the supplied
             *                        modules to the instrumented type's module. This will also ensure that the package
             *                        of the instrumented type is exported to the target module.
             * @param modules         The modules to add as a read edge to any transformed class's module.
             */
            public ModuleReadEdgeCompleting(Instrumentation instrumentation, boolean addTargetEdge, Set<? extends JavaModule> modules) {
                this.instrumentation = instrumentation;
                this.addTargetEdge = addTargetEdge;
                this.modules = modules;
            }

            public static Listener of(Instrumentation instrumentation, boolean addTargetEdge, Class<?>... type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void onTransformation(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, DynamicType dynamicType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A compound listener that allows to group several listeners in one instance.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Compound implements Listener {

            /**
             * The listeners that are represented by this compound listener in their application order.
             */
            private final List<Listener> listeners;

            /**
             * Creates a new compound listener.
             *
             * @param listener The listeners to apply in their application order.
             */
            public Compound(Listener... listener) {
                this(Arrays.asList(listener));
            }

            /**
             * Creates a new compound listener.
             *
             * @param listeners The listeners to apply in their application order.
             */
            public Compound(List<? extends Listener> listeners) {
                this.listeners = new ArrayList<Listener>();
                for (Listener listener : listeners) {
                    if (listener instanceof Compound) {
                        this.listeners.addAll(((Compound) listener).listeners);
                    } else if (!(listener instanceof NoOp)) {
                        this.listeners.add(listener);
                    }
                }
            }

            public void onDiscovery(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onTransformation(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, DynamicType dynamicType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onIgnored(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onComplete(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A circularity lock is responsible for preventing that a {@link ClassFileLocator} is used recursively.
     * This can happen when a class file transformation causes another class to be loaded. Without avoiding
     * such circularities, a class loading is aborted by a {@link ClassCircularityError} which causes the
     * class loading to fail.
     */
    interface CircularityLock {

        /**
         * Attempts to acquire a circularity lock.
         *
         * @return {@code true} if the lock was acquired successfully, {@code false} if it is already hold.
         */
        boolean acquire();

        /**
         * Releases the circularity lock if it is currently acquired.
         */
        void release();

        /**
         * An inactive circularity lock which is always acquirable.
         */
        enum Inactive implements CircularityLock {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public boolean acquire() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void release() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A circularity lock that surrounds the locking mechanism with a global lock to prevent that the
         * locking mechanism itself loads classes and causes a circularity issue.
         */
        abstract class WithInnerClassLoadingLock implements CircularityLock {

            /**
             * The default size of the global class loading lock array.
             */
            protected static final int DEFAULT_SIZE = 100;

            /**
             * An additional global lock that avoids circularity errors cause by class loading
             * by the locking mechanism.
             */
            private final TrivialLock[] lock;

            /**
             * Creates a circularity lock with a global outer lock.
             *
             * @param size The amount of locks used in parallel or {@code 0} if no global locks should be used.
             */
            protected WithInnerClassLoadingLock(int size) {
                lock = new TrivialLock[size];
                for (int index = 0; index < size; index++) {
                    this.lock[index] = new TrivialLock();
                }
            }

            public boolean acquire() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Acquires the actual lock for the current thread.
             *
             * @return {@code true} if the lock was acquired successfully, {@code false} if it is already hold.
             */
            protected abstract boolean doAcquire();

            /**
             * A trivial lock that monitors if a class is currently loaded by the current thread.
             */
            protected static class TrivialLock {

                /**
                 * If {@code true}, a class is currently loaded by the current lock.
                 */
                protected boolean locked;
            }
        }

        /**
         * A default implementation of a circularity lock. Since class loading already synchronizes on a class loader,
         * it suffices to apply a thread-local lock.
         */
        class Default extends WithInnerClassLoadingLock {

            /**
             * A map of threads to an unused boolean to emulate a thread-local state without using
             * thread locals. This avoids using thread-local maps and does not interfere with Java
             * fibers in case that an instrumentation is executed from a virtual thread where thread
             * locals are not permitted.
             */
            private final ConcurrentMap<Thread, Boolean> threads = new ConcurrentHashMap<Thread, Boolean>();

            /**
             * Creates a default lock with a default size for the amount of global locks.
             */
            public Default() {
                super(DEFAULT_SIZE);
            }

            /**
             * Creates a default lock with the supplied number of global locks.
             *
             * @param size The amount of locks used in parallel or {@code 0} if no global locks should be used.
             */
            public Default(int size) {
                super(size);
            }

            @Override
            protected boolean doAcquire() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void release() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected boolean isLocked() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A circularity lock that holds a global monitor and does not permit concurrent access.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Global extends WithInnerClassLoadingLock {

            /**
             * The lock to hold.
             */
            private final Lock lock;

            /**
             * The time to wait for the lock.
             */
            private final long time;

            /**
             * The time's time unit.
             */
            private final TimeUnit timeUnit;

            /**
             * Creates a new global circularity lock that does not wait for a release and a
             * default size for the amount of global locks.
             */
            public Global() {
                this(DEFAULT_SIZE);
            }

            /**
             * Creates a new global circularity lock with a default size for the amount of global locks.
             *
             * @param time     The time to wait for the lock.
             * @param timeUnit The time's time unit.
             */
            public Global(long time, TimeUnit timeUnit) {
                this(DEFAULT_SIZE, time, timeUnit);
            }

            /**
             * Creates a new global circularity lock that does not wait for a release.
             *
             * @param size The amount of locks used in parallel or {@code 0} if no global locks should be used.
             */
            public Global(int size) {
                this(size, 0, TimeUnit.MILLISECONDS);
            }

            /**
             * Creates a new global circularity lock.
             *
             * @param size     The amount of locks used in parallel or {@code 0} if no global locks should be used.
             * @param time     The time to wait for the lock.
             * @param timeUnit The time's time unit.
             */
            public Global(int size, long time, TimeUnit timeUnit) {
                super(size);
                lock = new ReentrantLock();
                this.time = time;
                this.timeUnit = timeUnit;
            }

            @Override
            protected boolean doAcquire() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void release() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A type strategy is responsible for creating a type builder for a type that is being instrumented.
     */
    interface TypeStrategy {

        /**
         * Creates a type builder for a given type.
         *
         * @param typeDescription       The type being instrumented.
         * @param byteBuddy             The Byte Buddy configuration.
         * @param classFileLocator      The class file locator to use.
         * @param methodNameTransformer The method name transformer to use.
         * @param classLoader           The instrumented type's class loader or {@code null} if the type is loaded by the bootstrap loader.
         * @param module                The instrumented type's module or {@code null} if it is not declared by a module.
         * @param protectionDomain      The instrumented type's protection domain or {@code null} if it does not define a protection domain.
         * @return A type builder for the given arguments.
         */
        DynamicType.Builder<?> builder(TypeDescription typeDescription, ByteBuddy byteBuddy, ClassFileLocator classFileLocator, MethodNameTransformer methodNameTransformer, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain);

        /**
         * Default implementations of type strategies.
         */
        enum Default implements TypeStrategy {

            /**
             * A definition handler that performs a rebasing for all types.
             */
            REBASE {

                public DynamicType.Builder<?> builder(TypeDescription typeDescription, ByteBuddy byteBuddy, ClassFileLocator classFileLocator, MethodNameTransformer methodNameTransformer, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * <p>
             * A definition handler that performs a redefinition for all types.
             * </p>
             * <p>
             * Note that the default agent builder is configured to apply a self initialization where a static class initializer
             * is added to the redefined class. This can be disabled by for example using a {@link InitializationStrategy.Minimal} or
             * {@link InitializationStrategy.NoOp}. Also, consider the constraints implied by {@link ByteBuddy#redefine(TypeDescription, ClassFileLocator)}.
             * </p>
             * <p>
             * For prohibiting any changes on a class file, use {@link AgentBuilder#disableClassFormatChanges()}
             * </p>
             */
            REDEFINE {

                public DynamicType.Builder<?> builder(TypeDescription typeDescription, ByteBuddy byteBuddy, ClassFileLocator classFileLocator, MethodNameTransformer methodNameTransformer, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * <p>
             * A definition handler that performs a redefinition for all types and ignores all methods that were not declared by the instrumented type.
             * </p>
             * <p>
             * Note that the default agent builder is configured to apply a self initialization where a static class initializer
             * is added to the redefined class. This can be disabled by for example using a {@link InitializationStrategy.Minimal} or
             * {@link InitializationStrategy.NoOp}. Also, consider the constraints implied by {@link ByteBuddy#redefine(TypeDescription, ClassFileLocator)}.
             * Using this strategy also configures Byte Buddy to create frozen instrumented types and discards any explicit configuration.
             * </p>
             * <p>
             * For prohibiting any changes on a class file, use {@link AgentBuilder#disableClassFormatChanges()}
             * </p>
             */
            REDEFINE_FROZEN {

                public DynamicType.Builder<?> builder(TypeDescription typeDescription, ByteBuddy byteBuddy, ClassFileLocator classFileLocator, MethodNameTransformer methodNameTransformer, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * <p>
             * A definition handler that performs a decoration of declared methods only. Using this type strategy
             * implies the limitations that are described by {@link ByteBuddy#decorate(TypeDescription, ClassFileLocator)}.
             * This type strategy can be useful when only applying {@link AsmVisitorWrapper}s without attempting to change
             * the class file layout..
             * </p>
             * <p>
             * Note that the default agent builder is configured to apply a self initialization where a static class initializer
             * is added to the redefined class. This can be disabled by for example using a {@link InitializationStrategy.Minimal} or
             * {@link InitializationStrategy.NoOp}. Also, consider the constraints implied by {@link ByteBuddy#redefine(TypeDescription, ClassFileLocator)}.
             * Using this strategy also configures Byte Buddy to create frozen instrumented types and discards any explicit configuration.
             * </p>
             * <p>
             * For prohibiting any changes on a class file, use {@link AgentBuilder#disableClassFormatChanges()}
             * </p>
             */
            DECORATE {

                public DynamicType.Builder<?> builder(TypeDescription typeDescription, ByteBuddy byteBuddy, ClassFileLocator classFileLocator, MethodNameTransformer methodNameTransformer, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

        }

        /**
         * A type strategy that applies a build {@link EntryPoint}.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ForBuildEntryPoint implements TypeStrategy {

            /**
             * The entry point to apply.
             */
            private final EntryPoint entryPoint;

            /**
             * Creates a new type strategy for an entry point.
             *
             * @param entryPoint The entry point to apply.
             */
            public ForBuildEntryPoint(EntryPoint entryPoint) {
                this.entryPoint = entryPoint;
            }

            public DynamicType.Builder<?> builder(TypeDescription typeDescription, ByteBuddy byteBuddy, ClassFileLocator classFileLocator, MethodNameTransformer methodNameTransformer, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A transformer allows to apply modifications to a {@link net.bytebuddy.dynamic.DynamicType}. Such a modification
     * is then applied to any instrumented type that was matched by the preceding matcher.
     */
    interface Transformer {

        /**
         * Allows for a transformation of a {@link net.bytebuddy.dynamic.DynamicType.Builder}.
         *
         * @param builder          The dynamic builder to transform.
         * @param typeDescription  The description of the type currently being instrumented.
         * @param classLoader      The class loader of the instrumented class. Might be {@code null} to represent the bootstrap class loader.
         * @param module           The class's module or {@code null} if the current VM does not support modules.
         * @param protectionDomain The protection domain of the transformed type or {@code null} if not available
         * @return A transformed version of the supplied {@code builder}.
         */
        DynamicType.Builder<?> transform(DynamicType.Builder<?> builder, TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain);

        /**
         * A transformer that applies a build {@link Plugin}. Note that a transformer is never completed as class loading
         * might happen dynamically such that plugins are not closed.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ForBuildPlugin implements Transformer {

            /**
             * The plugin to apply.
             */
            private final Plugin plugin;

            /**
             * Creates a new transformer for a build {@link Plugin}.
             *
             * @param plugin The plugin to apply.
             */
            public ForBuildPlugin(Plugin plugin) {
                this.plugin = plugin;
            }

            public DynamicType.Builder<?> transform(DynamicType.Builder<?> builder, TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A transformer for applying an {@link Advice} where this advice class might reference types of both the agent's and the user's
         * class loader. Using this transformer, it is possible to apply advice without including any library dependencies of this advice
         * class which are then rather looked up from the transformed class's class loader. For this to work, it is required to register
         * the advice class's class loader manually via the {@code include} methods and to reference the advice class by its fully-qualified
         * name. The advice class is then never loaded by rather described by a {@link TypePool}.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ForAdvice implements Transformer {

            /**
             * The advice to use.
             */
            private final Advice.WithCustomMapping advice;

            /**
             * The exception handler to register for the advice.
             */
            private final Advice.ExceptionHandler exceptionHandler;

            /**
             * The assigner to use for the advice.
             */
            private final Assigner assigner;

            /**
             * The class file locator to query for the advice class.
             */
            private final ClassFileLocator classFileLocator;

            /**
             * The pool strategy to use for looking up an advice.
             */
            private final PoolStrategy poolStrategy;

            /**
             * The location strategy to use for class loaders when resolving advice classes.
             */
            private final LocationStrategy locationStrategy;

            /**
             * The advice entries to apply.
             */
            private final List<Entry> entries;

            /**
             * The names of auxiliary types to inject.
             */
            private final List<String> auxiliaries;

            /**
             * Creates a new advice transformer with a default setup.
             */
            public ForAdvice() {
                this(Advice.withCustomMapping());
            }

            /**
             * Creates a new advice transformer which applies the given advice.
             *
             * @param advice The configured advice to use.
             */
            public ForAdvice(Advice.WithCustomMapping advice) {
                this(advice, Advice.ExceptionHandler.Default.SUPPRESSING, Assigner.DEFAULT, ClassFileLocator.NoOp.INSTANCE, PoolStrategy.Default.FAST, LocationStrategy.ForClassLoader.STRONG, Collections.<Entry>emptyList(), Collections.<String>emptyList());
            }

            /**
             * Creates a new advice transformer.
             *
             * @param advice           The configured advice to use.
             * @param exceptionHandler The exception handler to use.
             * @param assigner         The assigner to use.
             * @param classFileLocator The class file locator to use.
             * @param poolStrategy     The pool strategy to use for looking up an advice.
             * @param locationStrategy The location strategy to use for class loaders when resolving advice classes.
             * @param entries          The advice entries to apply.
             * @param auxiliaries      The names of auxiliary types to inject.
             */
            protected ForAdvice(Advice.WithCustomMapping advice, Advice.ExceptionHandler exceptionHandler, Assigner assigner, ClassFileLocator classFileLocator, PoolStrategy poolStrategy, LocationStrategy locationStrategy, List<Entry> entries, List<String> auxiliaries) {
                this.advice = advice;
                this.exceptionHandler = exceptionHandler;
                this.assigner = assigner;
                this.classFileLocator = classFileLocator;
                this.poolStrategy = poolStrategy;
                this.locationStrategy = locationStrategy;
                this.entries = entries;
                this.auxiliaries = auxiliaries;
            }

            public DynamicType.Builder<?> transform(DynamicType.Builder<?> builder, TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @SuppressWarnings("unused")
            protected AsmVisitorWrapper.ForDeclaredMethods.MethodVisitorWrapper wrap(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain, Advice advice) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected ForAdvice make(Advice.WithCustomMapping advice, Advice.ExceptionHandler exceptionHandler, Assigner assigner, ClassFileLocator classFileLocator, PoolStrategy poolStrategy, LocationStrategy locationStrategy, List<Entry> entries, List<String> auxiliaries) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice with(PoolStrategy poolStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice with(LocationStrategy locationStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice withExceptionHandler(Advice.ExceptionHandler exceptionHandler) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice with(Assigner assigner) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice include(ClassLoader... classLoader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice include(ClassFileLocator... classFileLocator) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice include(List<? extends ClassFileLocator> classFileLocators) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice advice(ElementMatcher<? super MethodDescription> matcher, String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice advice(LatentMatcher<? super MethodDescription> matcher, String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice advice(ElementMatcher<? super MethodDescription> matcher, String enter, String exit) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice advice(LatentMatcher<? super MethodDescription> matcher, String enter, String exit) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice auxiliary(String... auxiliary) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ForAdvice auxiliary(List<String> auxiliaries) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An entry for an advice to apply.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected abstract static class Entry {

                /**
                 * The matcher for advised methods.
                 */
                private final LatentMatcher<? super MethodDescription> matcher;

                /**
                 * Creates a new entry.
                 *
                 * @param matcher The matcher for advised methods.
                 */
                protected Entry(LatentMatcher<? super MethodDescription> matcher) {
                    this.matcher = matcher;
                }

                protected LatentMatcher<? super MethodDescription> getMatcher() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Resolves the advice for this entry.
                 *
                 * @param advice           The advice configuration.
                 * @param typePool         The type pool to use.
                 * @param classFileLocator The class file locator to use.
                 * @return The resolved advice.
                 */
                protected abstract Advice resolve(Advice.WithCustomMapping advice, TypePool typePool, ClassFileLocator classFileLocator);

                /**
                 * An entry for an advice class where both the (optional) entry and exit advice methods are declared by the same class.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class ForUnifiedAdvice extends Entry {

                    /**
                     * The name of the advice class.
                     */
                    protected final String name;

                    /**
                     * Creates a new entry for an advice class where both the (optional) entry and exit advice methods are declared by the same class.
                     *
                     * @param matcher The matcher for advised methods.
                     * @param name    The name of the advice class.
                     */
                    protected ForUnifiedAdvice(LatentMatcher<? super MethodDescription> matcher, String name) {
                        super(matcher);
                        this.name = name;
                    }

                    @Override
                    protected Advice resolve(Advice.WithCustomMapping advice, TypePool typePool, ClassFileLocator classFileLocator) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * An entry for an advice class where both entry and exit advice methods are declared by the different classes.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class ForSplitAdvice extends Entry {

                    /**
                     * The fully-qualified, binary name of the enter advice class.
                     */
                    private final String enter;

                    /**
                     * The fully-qualified, binary name of the exit advice class.
                     */
                    private final String exit;

                    /**
                     * Creates a new entry for an advice class with explicit entry and exit advice classes.
                     *
                     * @param matcher The matcher for advised methods.
                     * @param enter   The fully-qualified, binary name of the enter advice class.
                     * @param exit    The fully-qualified, binary name of the exit advice class.
                     */
                    protected ForSplitAdvice(LatentMatcher<? super MethodDescription> matcher, String enter, String exit) {
                        super(matcher);
                        this.enter = enter;
                        this.exit = exit;
                    }

                    @Override
                    protected Advice resolve(Advice.WithCustomMapping advice, TypePool typePool, ClassFileLocator classFileLocator) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A lazy dynamic type that only loads a class file representation on demand.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class LazyDynamicType extends DynamicType.AbstractBase {

                /**
                 * A description of the class to inject.
                 */
                private final TypeDescription typeDescription;

                /**
                 * The class file locator to use.
                 */
                private final ClassFileLocator classFileLocator;

                /**
                 * Creates a lazy dynamic type.
                 *
                 * @param typeDescription  A description of the class to inject.
                 * @param classFileLocator The class file locator to use.
                 */
                protected LazyDynamicType(TypeDescription typeDescription, ClassFileLocator classFileLocator) {
                    this.typeDescription = typeDescription;
                    this.classFileLocator = classFileLocator;
                }

                public TypeDescription getTypeDescription() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public byte[] getBytes() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public List<? extends DynamicType> getAuxiliaries() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public LoadedTypeInitializer getLoadedTypeInitializer() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * A type locator allows to specify how {@link TypeDescription}s are resolved by an {@link net.bytebuddy.agent.builder.AgentBuilder}.
     */
    interface PoolStrategy {

        /**
         * Creates a type pool for a given class file locator.
         *
         * @param classFileLocator The class file locator to use.
         * @param classLoader      The class loader for which the class file locator was
         *                         created or {@code null} if the boot loader.
         * @return A type pool for the supplied class file locator.
         */
        TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader);

        /**
         * Creates a type pool for a given class file locator. If a cache is used, the type that is
         * currently instrumented is not used.
         *
         * @param classFileLocator The class file locator to use.
         * @param classLoader      The class loader for which the class file locator
         *                         was created or {@code null} if the boot loader.
         * @param name             The name of the currently instrumented type.
         * @return A type pool for the supplied class file locator.
         */
        TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name);

        /**
         * <p>
         * A default type locator that resolves types only if any property that is not the type's name is requested.
         * </p>
         * <p>
         * The returned type pool uses a {@link net.bytebuddy.pool.TypePool.CacheProvider.Simple} and the
         * {@link ClassFileLocator} that is provided by the builder's {@link LocationStrategy}.
         * </p>
         */
        enum Default implements PoolStrategy {

            /**
             * A type locator that parses the code segment of each method for extracting information about parameter
             * names even if they are not explicitly included in a class file.
             *
             * @see net.bytebuddy.pool.TypePool.Default.ReaderMode#EXTENDED
             */
            EXTENDED(TypePool.Default.ReaderMode.EXTENDED),
            /**
             * A type locator that skips the code segment of each method and does therefore not extract information
             * about parameter names. Parameter names are still included if they are explicitly included in a class file.
             *
             * @see net.bytebuddy.pool.TypePool.Default.ReaderMode#FAST
             */
            FAST(TypePool.Default.ReaderMode.FAST);

            /**
             * The reader mode to apply by this type locator.
             */
            private final TypePool.Default.ReaderMode readerMode;

            /**
             * Creates a new type locator.
             *
             * @param readerMode The reader mode to apply by this type locator.
             */
            Default(TypePool.Default.ReaderMode readerMode) {
                this.readerMode = readerMode;
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * <p>
         * A default type locator that resolves types only if any property that is not the type's name is requested.
         * Additionally, the class file of a class is only parsed when a property that is not the modifiers, the
         * super class or the interface types is requeste.
         * </p>
         * <p>
         * The returned type pool uses a {@link net.bytebuddy.pool.TypePool.CacheProvider.Simple} and the
         * {@link ClassFileLocator} that is provided by the builder's {@link LocationStrategy}.
         * </p>
         */
        enum ExtraLazy implements PoolStrategy {

            /**
             * A type locator that parses the code segment of each method for extracting information about parameter
             * names even if they are not explicitly included in a class file.
             *
             * @see net.bytebuddy.pool.TypePool.Default.ReaderMode#EXTENDED
             */
            EXTENDED(TypePool.Default.ReaderMode.EXTENDED),
            /**
             * A type locator that skips the code segment of each method and does therefore not extract information
             * about parameter names. Parameter names are still included if they are explicitly included in a class file.
             *
             * @see net.bytebuddy.pool.TypePool.Default.ReaderMode#FAST
             */
            FAST(TypePool.Default.ReaderMode.FAST);

            /**
             * The reader mode to apply by this type locator.
             */
            private final TypePool.Default.ReaderMode readerMode;

            /**
             * Creates a new type locator.
             *
             * @param readerMode The reader mode to apply by this type locator.
             */
            ExtraLazy(TypePool.Default.ReaderMode readerMode) {
                this.readerMode = readerMode;
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * <p>
         * A type locator that resolves all type descriptions eagerly.
         * </p>
         * <p>
         * The returned type pool uses a {@link net.bytebuddy.pool.TypePool.CacheProvider.Simple} and the
         * {@link ClassFileLocator} that is provided by the builder's {@link LocationStrategy}.
         * </p>
         */
        enum Eager implements PoolStrategy {

            /**
             * A type locator that parses the code segment of each method for extracting information about parameter
             * names even if they are not explicitly included in a class file.
             *
             * @see net.bytebuddy.pool.TypePool.Default.ReaderMode#EXTENDED
             */
            EXTENDED(TypePool.Default.ReaderMode.EXTENDED),
            /**
             * A type locator that skips the code segment of each method and does therefore not extract information
             * about parameter names. Parameter names are still included if they are explicitly included in a class file.
             *
             * @see net.bytebuddy.pool.TypePool.Default.ReaderMode#FAST
             */
            FAST(TypePool.Default.ReaderMode.FAST);

            /**
             * The reader mode to apply by this type locator.
             */
            private final TypePool.Default.ReaderMode readerMode;

            /**
             * Creates a new type locator.
             *
             * @param readerMode The reader mode to apply by this type locator.
             */
            Eager(TypePool.Default.ReaderMode readerMode) {
                this.readerMode = readerMode;
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * <p>
         * A type locator that attempts loading a type if it cannot be located by the underlying lazy type pool.
         * </p>
         * <p>
         * The returned type pool uses a {@link net.bytebuddy.pool.TypePool.CacheProvider.Simple} and the
         * {@link ClassFileLocator} that is provided by the builder's {@link LocationStrategy}. Any types
         * are loaded via the instrumented type's {@link ClassLoader}.
         * </p>
         */
        enum ClassLoading implements PoolStrategy {

            /**
             * A type locator that parses the code segment of each method for extracting information about parameter
             * names even if they are not explicitly included in a class file.
             *
             * @see net.bytebuddy.pool.TypePool.Default.ReaderMode#EXTENDED
             */
            EXTENDED(TypePool.Default.ReaderMode.EXTENDED),
            /**
             * A type locator that skips the code segment of each method and does therefore not extract information
             * about parameter names. Parameter names are still included if they are explicitly included in a class file.
             *
             * @see net.bytebuddy.pool.TypePool.Default.ReaderMode#FAST
             */
            FAST(TypePool.Default.ReaderMode.FAST);

            /**
             * The reader mode to apply by this type locator.
             */
            private final TypePool.Default.ReaderMode readerMode;

            /**
             * Creates a new type locator.
             *
             * @param readerMode The reader mode to apply by this type locator.
             */
            ClassLoading(TypePool.Default.ReaderMode readerMode) {
                this.readerMode = readerMode;
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * <p>
         * A type locator that uses type pools but allows for the configuration of a custom cache provider by class loader. Note that a
         * {@link TypePool} can grow in size and that a static reference is kept to this pool by Byte Buddy's registration of a
         * {@link ClassFileTransformer} what can cause a memory leak if the supplied caches are not cleared on a regular basis. Also note
         * that a cache provider can be accessed concurrently by multiple {@link ClassLoader}s.
         * </p>
         * <p>
         * All types that are returned by the locator's type pool are resolved lazily.
         * </p>
         */
        @HashCodeAndEqualsPlugin.Enhance
        abstract class WithTypePoolCache implements PoolStrategy {

            /**
             * The reader mode to use for parsing a class file.
             */
            protected final TypePool.Default.ReaderMode readerMode;

            /**
             * The laziness mode to use for when to parse a class file.
             */
            protected final TypePool.Default.WithLazyResolution.LazinessMode lazinessMode;

            /**
             * Creates a new type locator that creates {@link TypePool}s but provides a custom {@link net.bytebuddy.pool.TypePool.CacheProvider}.
             *
             * @param readerMode The reader mode to use for parsing a class file.
             */
            protected WithTypePoolCache(TypePool.Default.ReaderMode readerMode) {
                this(readerMode, TypePool.Default.WithLazyResolution.LazinessMode.NAME);
            }

            /**
             * Creates a new type locator that creates {@link TypePool}s but provides a custom {@link net.bytebuddy.pool.TypePool.CacheProvider}.
             *
             * @param readerMode   The reader mode to use for parsing a class file.
             * @param lazinessMode The laziness mode to use for when to parse a class file.
             */
            protected WithTypePoolCache(TypePool.Default.ReaderMode readerMode, TypePool.Default.WithLazyResolution.LazinessMode lazinessMode) {
                this.readerMode = readerMode;
                this.lazinessMode = lazinessMode;
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypePool typePool(ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Locates a cache provider for a given class loader.
             *
             * @param classLoader The class loader for which to locate a cache. This class loader might
             *                    be {@code null} to represent the bootstrap loader.
             * @return The cache provider to use.
             */
            protected abstract TypePool.CacheProvider locate(@MaybeNull ClassLoader classLoader);

            /**
             * An implementation of a type locator {@link WithTypePoolCache} (note documentation of the linked class) that is based on a
             * {@link ConcurrentMap}. It is the responsibility of the type locator's user to avoid the type locator from leaking memory.
             */
            @HashCodeAndEqualsPlugin.Enhance
            public static class Simple extends WithTypePoolCache {

                /**
                 * A default value for marking the boostrap class loader.
                 */
                private static final ClassLoader BOOTSTRAP_MARKER = doPrivileged(BootstrapMarkerAction.INSTANCE);

                /**
                 * The concurrent map that is used for storing a cache provider per class loader.
                 */
                private final ConcurrentMap<? super ClassLoader, TypePool.CacheProvider> cacheProviders;

                /**
                 * Creates a new type locator that caches a cache provider per class loader in a concurrent map. The type
                 * locator uses a fast {@link net.bytebuddy.pool.TypePool.Default.ReaderMode}.
                 *
                 * @param cacheProviders The concurrent map that is used for storing a cache provider per class loader.
                 */
                public Simple(ConcurrentMap<? super ClassLoader, TypePool.CacheProvider> cacheProviders) {
                    this(TypePool.Default.ReaderMode.FAST, cacheProviders);
                }

                /**
                 * Creates a new type locator that caches a cache provider per class loader in a concurrent map.
                 *
                 * @param readerMode     The reader mode to use for parsing a class file.
                 * @param cacheProviders The concurrent map that is used for storing a cache provider per class loader.
                 */
                public Simple(TypePool.Default.ReaderMode readerMode, ConcurrentMap<? super ClassLoader, TypePool.CacheProvider> cacheProviders) {
                    super(readerMode);
                    this.cacheProviders = cacheProviders;
                }

                /**
                 * Creates a new type locator that caches a cache provider per class loader in a concurrent map.
                 *
                 * @param readerMode     The reader mode to use for parsing a class file.
                 * @param lazinessMode   The laziness mode to use for when to parse a class file.
                 * @param cacheProviders The concurrent map that is used for storing a cache provider per class loader.
                 */
                public Simple(TypePool.Default.ReaderMode readerMode, TypePool.Default.WithLazyResolution.LazinessMode lazinessMode, ConcurrentMap<? super ClassLoader, TypePool.CacheProvider> cacheProviders) {
                    super(readerMode, lazinessMode);
                    this.cacheProviders = cacheProviders;
                }

                /**
                 * A proxy for {@code java.security.AccessController#doPrivileged} that is activated if available.
                 *
                 * @param action The action to execute from a privileged context.
                 * @param <T>    The type of the action's resolved value.
                 * @return The action's resolved value.
                 */
                @AccessControllerPlugin.Enhance
                private static <T> T doPrivileged(PrivilegedAction<T> action) {
                    return action.run();
                }

                @Override
                protected TypePool.CacheProvider locate(@MaybeNull ClassLoader classLoader) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                protected ClassLoader getBootstrapMarkerLoader() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An action that creates a class loader to mark the bootstrap loader without using {@code null}.
                 */
                protected enum BootstrapMarkerAction implements PrivilegedAction<ClassLoader> {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public ClassLoader run() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }
    }

    /**
     * An initialization strategy which determines the handling of {@link net.bytebuddy.implementation.LoadedTypeInitializer}s
     * and the loading of auxiliary types. The agent builder does not reuse the {@link TypeResolutionStrategy} as Javaagents cannot access
     * a loaded class after a transformation such that different initialization strategies become meaningful.
     */
    interface InitializationStrategy {

        /**
         * Creates a new dispatcher for injecting this initialization strategy during a transformation process.
         *
         * @return The dispatcher to be used.
         */
        Dispatcher dispatcher();

        /**
         * A dispatcher for changing a class file to adapt a self-initialization strategy.
         */
        interface Dispatcher {

            /**
             * Transforms the instrumented type to implement an appropriate initialization strategy.
             *
             * @param builder The builder which should implement the initialization strategy.
             * @return The given {@code builder} with the initialization strategy applied.
             */
            DynamicType.Builder<?> apply(DynamicType.Builder<?> builder);

            /**
             * Registers a dynamic type for initialization and/or begins the initialization process.
             *
             * @param dynamicType       The dynamic type that is created.
             * @param classLoader       The class loader of the dynamic type which can be {@code null} to represent the bootstrap class loader.
             * @param protectionDomain  The instrumented type's protection domain or {@code null} if no protection domain is available.
             * @param injectionStrategy The injection strategy to use.
             */
            void register(DynamicType dynamicType, @MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain, InjectionStrategy injectionStrategy);
        }

        /**
         * A non-initializing initialization strategy.
         */
        enum NoOp implements InitializationStrategy, Dispatcher {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public Dispatcher dispatcher() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public DynamicType.Builder<?> apply(DynamicType.Builder<?> builder) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void register(DynamicType dynamicType, @MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain, InjectionStrategy injectionStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An initialization strategy that loads auxiliary types before loading the instrumented type. This strategy skips all types
         * that are a subtype of the instrumented type which would cause a premature loading of the instrumented type and abort
         * the instrumentation process.
         */
        enum Minimal implements InitializationStrategy, Dispatcher {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public Dispatcher dispatcher() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public DynamicType.Builder<?> apply(DynamicType.Builder<?> builder) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void register(DynamicType dynamicType, @MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain, InjectionStrategy injectionStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An initialization strategy that adds a code block to an instrumented type's type initializer which
         * then calls a specific class that is responsible for the explicit initialization.
         */
        @HashCodeAndEqualsPlugin.Enhance
        abstract class SelfInjection implements InitializationStrategy {

            /**
             * The nexus accessor to use.
             */
            protected final NexusAccessor nexusAccessor;

            /**
             * Creates a new self-injection strategy.
             *
             * @param nexusAccessor The nexus accessor to use.
             */
            protected SelfInjection(NexusAccessor nexusAccessor) {
                this.nexusAccessor = nexusAccessor;
            }

            @SuppressFBWarnings(value = "DMI_RANDOM_USED_ONLY_ONCE", justification = "Avoids thread-contention.")
            public InitializationStrategy.Dispatcher dispatcher() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Creates a new dispatcher.
             *
             * @param identification The identification code to use.
             * @return An appropriate dispatcher for an initialization strategy.
             */
            protected abstract InitializationStrategy.Dispatcher dispatcher(int identification);

            /**
             * A dispatcher for a self-initialization strategy.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected abstract static class Dispatcher implements InitializationStrategy.Dispatcher {

                /**
                 * The nexus accessor to use.
                 */
                protected final NexusAccessor nexusAccessor;

                /**
                 * A random identification for the applied self-initialization.
                 */
                protected final int identification;

                /**
                 * Creates a new dispatcher.
                 *
                 * @param nexusAccessor  The nexus accessor to use.
                 * @param identification A random identification for the applied self-initialization.
                 */
                protected Dispatcher(NexusAccessor nexusAccessor, int identification) {
                    this.nexusAccessor = nexusAccessor;
                    this.identification = identification;
                }

                public DynamicType.Builder<?> apply(DynamicType.Builder<?> builder) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A type initializer that injects all auxiliary types of the instrumented type.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class InjectingInitializer implements LoadedTypeInitializer {

                    /**
                     * The instrumented type.
                     */
                    private final TypeDescription instrumentedType;

                    /**
                     * The auxiliary types to inject.
                     */
                    private final Set<TypeDescription> auxiliaryTypes;

                    /**
                     * The class file locator to use.
                     */
                    private final ClassFileLocator classFileLocator;

                    /**
                     * The instrumented types and auxiliary types mapped to their loaded type initializers.
                     * The instrumented types and auxiliary types mapped to their loaded type initializers.
                     */
                    private final Map<TypeDescription, LoadedTypeInitializer> loadedTypeInitializers;

                    /**
                     * The class injector to use.
                     */
                    private final ClassInjector classInjector;

                    /**
                     * Creates a new injection initializer.
                     *
                     * @param instrumentedType       The instrumented type.
                     * @param auxiliaryTypes         The auxiliary types to inject.
                     * @param classFileLocator       The class file locator to use.
                     * @param loadedTypeInitializers The instrumented types and auxiliary types mapped to their loaded type initializers.
                     * @param classInjector          The class injector to use.
                     */
                    protected InjectingInitializer(TypeDescription instrumentedType, Set<TypeDescription> auxiliaryTypes, ClassFileLocator classFileLocator, Map<TypeDescription, LoadedTypeInitializer> loadedTypeInitializers, ClassInjector classInjector) {
                        this.instrumentedType = instrumentedType;
                        this.auxiliaryTypes = auxiliaryTypes;
                        this.classFileLocator = classFileLocator;
                        this.loadedTypeInitializers = loadedTypeInitializers;
                        this.classInjector = classInjector;
                    }

                    public void onLoad(Class<?> type) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isAlive() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A form of self-injection where auxiliary types that are annotated by
             * {@link net.bytebuddy.implementation.auxiliary.AuxiliaryType.SignatureRelevant} of the instrumented type are loaded lazily and
             * any other auxiliary type is loaded eagerly.
             */
            public static class Split extends SelfInjection {

                /**
                 * Creates a new split self-injection strategy that uses a default nexus accessor.
                 */
                public Split() {
                    this(new NexusAccessor());
                }

                /**
                 * Creates a new split self-injection strategy that uses the supplied nexus accessor.
                 *
                 * @param nexusAccessor The nexus accessor to use.
                 */
                public Split(NexusAccessor nexusAccessor) {
                    super(nexusAccessor);
                }

                @Override
                protected InitializationStrategy.Dispatcher dispatcher(int identification) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A dispatcher for the {@link net.bytebuddy.agent.builder.AgentBuilder.InitializationStrategy.SelfInjection.Split} strategy.
                 */
                protected static class Dispatcher extends SelfInjection.Dispatcher {

                    /**
                     * Creates a new split dispatcher.
                     *
                     * @param nexusAccessor  The nexus accessor to use.
                     * @param identification A random identification for the applied self-initialization.
                     */
                    protected Dispatcher(NexusAccessor nexusAccessor, int identification) {
                        super(nexusAccessor, identification);
                    }

                    public void register(DynamicType dynamicType, @MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain, InjectionStrategy injectionStrategy) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A form of self-injection where any auxiliary type is loaded lazily.
             */
            public static class Lazy extends SelfInjection {

                /**
                 * Creates a new lazy self-injection strategy that uses a default nexus accessor.
                 */
                public Lazy() {
                    this(new NexusAccessor());
                }

                /**
                 * Creates a new lazy self-injection strategy that uses the supplied nexus accessor.
                 *
                 * @param nexusAccessor The nexus accessor to use.
                 */
                public Lazy(NexusAccessor nexusAccessor) {
                    super(nexusAccessor);
                }

                @Override
                protected InitializationStrategy.Dispatcher dispatcher(int identification) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A dispatcher for the {@link net.bytebuddy.agent.builder.AgentBuilder.InitializationStrategy.SelfInjection.Lazy} strategy.
                 */
                protected static class Dispatcher extends SelfInjection.Dispatcher {

                    /**
                     * Creates a new lazy dispatcher.
                     *
                     * @param nexusAccessor  The nexus accessor to use.
                     * @param identification A random identification for the applied self-initialization.
                     */
                    protected Dispatcher(NexusAccessor nexusAccessor, int identification) {
                        super(nexusAccessor, identification);
                    }

                    public void register(DynamicType dynamicType, @MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain, InjectionStrategy injectionStrategy) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A form of self-injection where any auxiliary type is loaded eagerly.
             */
            public static class Eager extends SelfInjection {

                /**
                 * Creates a new eager self-injection strategy that uses a default nexus accessor.
                 */
                public Eager() {
                    this(new NexusAccessor());
                }

                /**
                 * Creates a new eager self-injection strategy that uses the supplied nexus accessor.
                 *
                 * @param nexusAccessor The nexus accessor to use.
                 */
                public Eager(NexusAccessor nexusAccessor) {
                    super(nexusAccessor);
                }

                @Override
                protected InitializationStrategy.Dispatcher dispatcher(int identification) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A dispatcher for the {@link net.bytebuddy.agent.builder.AgentBuilder.InitializationStrategy.SelfInjection.Eager} strategy.
                 */
                protected static class Dispatcher extends SelfInjection.Dispatcher {

                    /**
                     * Creates a new eager dispatcher.
                     *
                     * @param nexusAccessor  The nexus accessor to use.
                     * @param identification A random identification for the applied self-initialization.
                     */
                    protected Dispatcher(NexusAccessor nexusAccessor, int identification) {
                        super(nexusAccessor, identification);
                    }

                    public void register(DynamicType dynamicType, @MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain, InjectionStrategy injectionStrategy) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }
    }

    /**
     * A strategy for injecting auxiliary types into a class loader.
     */
    interface InjectionStrategy {

        /**
         * Resolves the class injector to use for a given class loader and protection domain.
         *
         * @param classLoader      The class loader to use or {@code null} if using the bootstrap loader.
         * @param protectionDomain The protection domain to use or {@code null} if all privileges should be assigned.
         * @return The class injector to use.
         */
        ClassInjector resolve(@MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain);

        /**
         * An injection strategy that does not permit class injection.
         */
        enum Disabled implements InjectionStrategy {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public ClassInjector resolve(@MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An injection strategy that uses Java reflection. This strategy is not capable of injecting classes into the bootstrap class loader.
         */
        enum UsingReflection implements InjectionStrategy {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public ClassInjector resolve(@MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An injection strategy that uses {@code sun.misc.Unsafe} or {@code jdk.internal.misc.Unsafe} to inject classes.
         */
        enum UsingUnsafe implements InjectionStrategy {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public ClassInjector resolve(@MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An injection strategy that uses a factory for creating an unsafe injector.
             */
            @HashCodeAndEqualsPlugin.Enhance
            public static class OfFactory implements InjectionStrategy {

                /**
                 * The factory to use for creating an unsafe injector.
                 */
                private final ClassInjector.UsingUnsafe.Factory factory;

                /**
                 * Creates an injection strategy based on a factory.
                 *
                 * @param factory The factory to use for creating an unsafe injector.
                 */
                public OfFactory(ClassInjector.UsingUnsafe.Factory factory) {
                    this.factory = factory;
                }

                public ClassInjector resolve(@MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * An injection strategy that uses JNA to inject classes. This strategy is only available if JNA was added as a dependency.
         */
        enum UsingJna implements InjectionStrategy {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public ClassInjector resolve(@MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An injection strategy that uses bootstrap injection using an {@link Instrumentation} instance.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class UsingInstrumentation implements InjectionStrategy {

            /**
             * The instrumentation instance to use.
             */
            private final Instrumentation instrumentation;

            /**
             * The folder to store jar files being used for bootstrap injection.
             */
            private final File folder;

            /**
             * Creates a new bootstrap injection strategy.
             *
             * @param instrumentation The instrumentation instance to use.
             * @param folder          The folder to store jar files being used for bootstrap injection.
             */
            public UsingInstrumentation(Instrumentation instrumentation, File folder) {
                this.instrumentation = instrumentation;
                this.folder = folder;
            }

            public ClassInjector resolve(@MaybeNull ClassLoader classLoader, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A description strategy is responsible for resolving a {@link TypeDescription} when transforming or retransforming/-defining a type.
     */
    interface DescriptionStrategy {

        /**
         * Indicates if this description strategy makes use of loaded type information and yields a different type description if no loaded type is available.
         *
         * @return {@code true} if this description strategy prefers loaded type information when describing a type and only uses a type pool
         * if loaded type information is not available.
         */
        boolean isLoadedFirst();

        /**
         * Describes the given type.
         *
         * @param name            The binary name of the type to describe.
         * @param type            The type that is being redefined, if a redefinition is applied or {@code null} if no redefined type is available.
         * @param typePool        The type pool to use for locating a type if required.
         * @param classLoader     The type's class loader where {@code null} represents the bootstrap class loader.
         * @param circularityLock The currently used circularity lock.
         * @param module          The type's module or {@code null} if the current VM does not support modules.
         * @return An appropriate type description.
         */
        TypeDescription apply(String name, @MaybeNull Class<?> type, TypePool typePool, CircularityLock circularityLock, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module);

        /**
         * Default implementations of a {@link DescriptionStrategy}.
         */
        enum Default implements DescriptionStrategy {

            /**
             * A description type strategy represents a type as a {@link net.bytebuddy.description.type.TypeDescription.ForLoadedType} if a
             * retransformation or redefinition is applied on a type. Using a loaded type typically results in better performance as no
             * I/O is required for resolving type descriptions. However, any interaction with the type is carried out via the Java reflection
             * API. Using the reflection API triggers eager loading of any type that is part of a method or field signature. If any of these
             * types are missing from the class path, this eager loading will cause a {@link NoClassDefFoundError}. Some Java code declares
             * optional dependencies to other classes which are only realized if the optional dependency is present. Such code relies on the
             * Java reflection API not being used for types using optional dependencies.
             *
             * @see FallbackStrategy.Simple#ENABLED
             * @see FallbackStrategy.ByThrowableType#ofOptionalTypes()
             */
            HYBRID(true) {

                public TypeDescription apply(String name, @MaybeNull Class<?> type, TypePool typePool, CircularityLock circularityLock, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * <p>
             * A description strategy that always describes Java types using a {@link TypePool}. This requires that any type - even if it is already
             * loaded and a {@link Class} instance is available - is processed as a non-loaded type description. Doing so can cause overhead as processing
             * loaded types is supported very efficiently by a JVM.
             * </p>
             * <p>
             * Avoiding the usage of loaded types can improve robustness as this approach does not rely on the Java reflection API which triggers eager
             * validation of this loaded type which can fail an application if optional types are used by any types field or method signatures. Also, it
             * is possible to guarantee debugging meta data to be available also for retransformed or redefined types if a {@link TypeStrategy} specifies
             * the extraction of such meta data.
             * </p>
             */
            POOL_ONLY(false) {

                public TypeDescription apply(String name, @MaybeNull Class<?> type, TypePool typePool, CircularityLock circularityLock, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * <p>
             * A description strategy that always describes Java types using a {@link TypePool} unless a type cannot be resolved by a pool and a loaded
             * {@link Class} instance  is available. Doing so can cause overhead as processing loaded types is supported very efficiently by a JVM.
             * </p>
             * <p>
             * Avoiding the usage of loaded types can improve robustness as this approach does not rely on the Java reflection API which triggers eager
             * validation of this loaded type which can fail an application if optional types are used by any types field or method signatures. Also, it
             * is possible to guarantee debugging meta data to be available also for retransformed or redefined types if a {@link TypeStrategy} specifies
             * the extraction of such meta data.
             * </p>
             */
            POOL_FIRST(false) {

                public TypeDescription apply(String name, @MaybeNull Class<?> type, TypePool typePool, CircularityLock circularityLock, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ;

            /**
             * Indicates if loaded type information is preferred over using a type pool for describing a type.
             */
            private final boolean loadedFirst;

            /**
             * Indicates if loaded type information is preferred over using a type pool for describing a type.
             *
             * @param loadedFirst {@code true} if loaded type information is preferred over using a type pool for describing a type.
             */
            Default(boolean loadedFirst) {
                this.loadedFirst = loadedFirst;
            }

            public DescriptionStrategy withSuperTypeLoading() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isLoadedFirst() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public DescriptionStrategy withSuperTypeLoading(ExecutorService executorService) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * <p>
         * A description strategy that enforces the loading of any super type of a type description but delegates the actual type description
         * to another description strategy.
         * </p>
         * <p>
         * <b>Warning</b>: When using this description strategy, a type is not instrumented if any of its subtypes is loaded first.
         * The instrumentation API does not submit such types to a class file transformer on most VM implementations.
         * </p>
         */
        @HashCodeAndEqualsPlugin.Enhance
        class SuperTypeLoading implements DescriptionStrategy {

            /**
             * The delegate description strategy.
             */
            private final DescriptionStrategy delegate;

            /**
             * Creates a new description strategy that enforces loading of a super type.
             *
             * @param delegate The delegate description strategy.
             */
            public SuperTypeLoading(DescriptionStrategy delegate) {
                this.delegate = delegate;
            }

            public boolean isLoadedFirst() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription apply(String name, @MaybeNull Class<?> type, TypePool typePool, CircularityLock circularityLock, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A class loading delegate that unlocks the circularity lock during class loading.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class UnlockingClassLoadingDelegate implements TypeDescription.SuperTypeLoading.ClassLoadingDelegate {

                /**
                 * The circularity lock to unlock.
                 */
                private final CircularityLock circularityLock;

                /**
                 * Creates an unlocking class loading delegate.
                 *
                 * @param circularityLock The circularity lock to unlock.
                 */
                protected UnlockingClassLoadingDelegate(CircularityLock circularityLock) {
                    this.circularityLock = circularityLock;
                }

                public Class<?> load(String name, @MaybeNull ClassLoader classLoader) throws ClassNotFoundException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * <p>
             * A description strategy that enforces the loading of any super type of a type description but delegates the actual type description
             * to another description strategy.
             * </p>
             * <p>
             * <b>Note</b>: This description strategy delegates class loading to another thread in order to enforce the instrumentation of any
             * unloaded super type. This requires the executor service to supply at least as many threads as the deepest type hierarchy within the
             * application minus one for the instrumented type as class loading blocks any thread until all of its super types are loaded. These
             * threads are typically short lived which predestines the use of a {@link Executors#newCachedThreadPool()} without any upper bound
             * for the maximum number of created threads.
             * </p>
             * <p>
             * <b>Important</b>: This strategy can dead-lock under two circumstances:
             * </p>
             * <ul>
             * <li>
             * <b>Classes declare circularities</b>: Under normal circumstances, such scenarios result in a {@link ClassCircularityError} but
             * can result in dead-locks when using this instrumentation strategy.
             * </li>
             * <li>
             * <b>Class loaders declare custom locks</b>: If a class loader locks another lock but itself during class loading, this lock cannot
             * be released by this strategy.
             * </li>
             * </ul>
             * <p>
             * For the above reasons, it is not recommended to use this strategy when the target class loader is unknown or if the target application
             * might contain corrupt class files.
             * </p>
             */
            @HashCodeAndEqualsPlugin.Enhance
            public static class Asynchronous implements DescriptionStrategy {

                /**
                 * The delegate description strategy.
                 */
                private final DescriptionStrategy delegate;

                /**
                 * The executor service to use for loading super types.
                 */
                private final ExecutorService executorService;

                /**
                 * Creates a new description strategy that enforces super type loading from another thread.
                 *
                 * @param delegate        The delegate description strategy.
                 * @param executorService The executor service to use for loading super types.
                 */
                public Asynchronous(DescriptionStrategy delegate, ExecutorService executorService) {
                    this.delegate = delegate;
                    this.executorService = executorService;
                }

                public boolean isLoadedFirst() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription apply(String name, @MaybeNull Class<?> type, TypePool typePool, CircularityLock circularityLock, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A class loading delegate that delegates loading of the super type to another thread.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class ThreadSwitchingClassLoadingDelegate implements TypeDescription.SuperTypeLoading.ClassLoadingDelegate {

                    /**
                     * The executor service to delegate class loading to.
                     */
                    private final ExecutorService executorService;

                    /**
                     * Creates a new thread-switching class loading delegate.
                     *
                     * @param executorService The executor service to delegate class loading to.
                     */
                    protected ThreadSwitchingClassLoadingDelegate(ExecutorService executorService) {
                        this.executorService = executorService;
                    }

                    public Class<?> load(String name, @MaybeNull ClassLoader classLoader) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A class loading action that simply loads a type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    protected static class SimpleClassLoadingAction implements Callable<Class<?>> {

                        /**
                         * The loaded type's name.
                         */
                        private final String name;

                        /**
                         * The type's class loader or {@code null} if the type is loaded by the bootstrap loader.
                         */
                        @MaybeNull
                        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                        private final ClassLoader classLoader;

                        /**
                         * Creates a simple class loading action.
                         *
                         * @param name        The loaded type's name.
                         * @param classLoader The type's class loader or {@code null} if the type is loaded by the bootstrap loader.
                         */
                        protected SimpleClassLoadingAction(String name, @MaybeNull ClassLoader classLoader) {
                            this.name = name;
                            this.classLoader = classLoader;
                        }

                        public Class<?> call() throws ClassNotFoundException {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A class loading action that notifies the class loader's lock after the type was loaded.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    protected static class NotifyingClassLoadingAction implements Callable<Class<?>> {

                        /**
                         * The loaded type's name.
                         */
                        private final String name;

                        /**
                         * The type's class loader which must not be the boot loader, i.e {@code null}.
                         */
                        private final ClassLoader classLoader;

                        /**
                         * The signal that indicates the completion of the class loading with {@code false}.
                         */
                        private final AtomicBoolean signal;

                        /**
                         * Creates a notifying class loading action.
                         *
                         * @param name        The loaded type's name.
                         * @param classLoader The type's class loader which must not be the boot loader, i.e {@code null}.
                         * @param signal      The signal that indicates the completion of the class loading with {@code false}.
                         */
                        protected NotifyingClassLoadingAction(String name, ClassLoader classLoader, AtomicBoolean signal) {
                            this.name = name;
                            this.classLoader = classLoader;
                            this.signal = signal;
                        }

                        public Class<?> call() throws ClassNotFoundException {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }
        }
    }

    /**
     * A strategy for creating a {@link ClassFileLocator} when instrumenting a type.
     */
    interface LocationStrategy {

        /**
         * Creates a class file locator for a given class loader and module combination.
         *
         * @param classLoader The class loader that is loading an instrumented type. Might be {@code null} to represent the bootstrap class loader.
         * @param module      The type's module or {@code null} if Java modules are not supported on the current VM.
         * @return The class file locator to use.
         */
        ClassFileLocator classFileLocator(@MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module);

        /**
         * A location strategy that never locates any byte code.
         */
        enum NoOp implements LocationStrategy {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public ClassFileLocator classFileLocator(@MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A location strategy that locates class files by querying an instrumented type's {@link ClassLoader}.
         */
        enum ForClassLoader implements LocationStrategy {

            /**
             * A location strategy that keeps a strong reference to the class loader the created class file locator represents.
             */
            STRONG {

                public ClassFileLocator classFileLocator(@MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * A location strategy that keeps a weak reference to the class loader the created class file locator represents.
             * As a consequence, any returned class file locator stops working once the represented class loader is garbage collected.
             */
            WEAK {

                public ClassFileLocator classFileLocator(@MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ;

            public LocationStrategy withFallbackTo(ClassFileLocator... classFileLocator) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public LocationStrategy withFallbackTo(Collection<? extends ClassFileLocator> classFileLocators) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public LocationStrategy withFallbackTo(LocationStrategy... locationStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public LocationStrategy withFallbackTo(List<? extends LocationStrategy> locationStrategies) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A simple location strategy that queries a given class file locator.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Simple implements LocationStrategy {

            /**
             * The class file locator to query.
             */
            private final ClassFileLocator classFileLocator;

            /**
             * A simple location strategy that queries a given class file locator.
             *
             * @param classFileLocator The class file locator to query.
             */
            public Simple(ClassFileLocator classFileLocator) {
                this.classFileLocator = classFileLocator;
            }

            public ClassFileLocator classFileLocator(@MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A compound location strategy that applies a list of location strategies.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Compound implements LocationStrategy {

            /**
             * The location strategies in their application order.
             */
            private final List<LocationStrategy> locationStrategies;

            /**
             * Creates a new compound location strategy.
             *
             * @param locationStrategy The location strategies in their application order.
             */
            public Compound(LocationStrategy... locationStrategy) {
                this(Arrays.asList(locationStrategy));
            }

            /**
             * Creates a new compound location strategy.
             *
             * @param locationStrategies The location strategies in their application order.
             */
            public Compound(List<? extends LocationStrategy> locationStrategies) {
                this.locationStrategies = new ArrayList<LocationStrategy>();
                for (LocationStrategy locationStrategy : locationStrategies) {
                    if (locationStrategy instanceof Compound) {
                        this.locationStrategies.addAll(((Compound) locationStrategy).locationStrategies);
                    } else if (!(locationStrategy instanceof NoOp)) {
                        this.locationStrategies.add(locationStrategy);
                    }
                }
            }

            public ClassFileLocator classFileLocator(@MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A fallback strategy allows to reattempt a transformation or a consideration for redefinition/retransformation in case an exception
     * occurs. Doing so, it is possible to use a {@link TypePool} rather than using a loaded type description backed by a {@link Class}.
     * Loaded types can raise exceptions and errors if a {@link ClassLoader} cannot resolve all types that this class references. Using
     * a type pool, such errors can be avoided as type descriptions can be resolved lazily, avoiding such errors.
     */
    interface FallbackStrategy {

        /**
         * Returns {@code true} if the supplied type and throwable combination should result in a reattempt where the
         * loaded type is not used for querying information.
         *
         * @param type      The loaded type that was queried during the transformation attempt.
         * @param throwable The error or exception that was caused during the transformation.
         * @return {@code true} if the supplied type and throwable combination should
         */
        boolean isFallback(Class<?> type, Throwable throwable);

        /**
         * A simple fallback strategy that either always reattempts a transformation or never does so.
         */
        enum Simple implements FallbackStrategy {

            /**
             * An enabled fallback strategy that always attempts a new trial.
             */
            ENABLED(true),
            /**
             * A disabled fallback strategy that never attempts a new trial.
             */
            DISABLED(false);

            /**
             * {@code true} if this fallback strategy is enabled.
             */
            private final boolean enabled;

            /**
             * Creates a new default fallback strategy.
             *
             * @param enabled {@code true} if this fallback strategy is enabled.
             */
            Simple(boolean enabled) {
                this.enabled = enabled;
            }

            public boolean isFallback(Class<?> type, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A fallback strategy that discriminates by the type of the {@link Throwable} that triggered a request.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ByThrowableType implements FallbackStrategy {

            /**
             * A set of throwable types that should trigger a fallback attempt.
             */
            private final Set<? extends Class<? extends Throwable>> types;

            /**
             * Creates a new throwable type-discriminating fallback strategy.
             *
             * @param type The throwable types that should trigger a fallback.
             */
            @SafeVarargsPlugin.Enhance
            // In absence of @SafeVarargs
            @SuppressWarnings("unchecked")
            public ByThrowableType(Class<? extends Throwable>... type) {
                this(new HashSet<Class<? extends Throwable>>(Arrays.asList(type)));
            }

            /**
             * Creates a new throwable type-discriminating fallback strategy.
             *
             * @param types The throwable types that should trigger a fallback.
             */
            public ByThrowableType(Set<? extends Class<? extends Throwable>> types) {
                this.types = types;
            }

            // In absence of @SafeVarargs
            @SuppressWarnings("unchecked")
            public static FallbackStrategy ofOptionalTypes() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isFallback(Class<?> type, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A listener that is notified during the installation and the resetting of a class file transformer.
     */
    interface InstallationListener {

        /**
         * Indicates that an exception is handled.
         */
        @AlwaysNull
        Throwable SUPPRESS_ERROR = null;

        /**
         * Invoked prior to the installation of a class file transformer.
         *
         * @param instrumentation      The instrumentation on which the class file transformer is installed.
         * @param classFileTransformer The class file transformer that is being installed.
         */
        void onBeforeInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer);

        /**
         * Invoked upon the successful installation of a class file transformer. This method is only invoked if no error occurred during the
         * installation or if such an error was handled by {@link InstallationListener#onError(Instrumentation, ResettableClassFileTransformer, Throwable)}.
         *
         * @param instrumentation      The instrumentation on which the class file transformer is installed.
         * @param classFileTransformer The class file transformer that is being installed.
         */
        void onInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer);

        /**
         * Invoked if an installation causes an error. The listener has an opportunity to handle the error. This method is invoked prior to
         * {@link InstallationListener#onInstall(Instrumentation, ResettableClassFileTransformer)}.
         *
         * @param instrumentation      The instrumentation on which the class file transformer is installed.
         * @param classFileTransformer The class file transformer that is being installed.
         * @param throwable            The throwable that causes the error.
         * @return The error to propagate or {@code null} if the error is handled. Any subsequent listeners are not called if the exception is handled.
         */
        @MaybeNull
        Throwable onError(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, Throwable throwable);

        /**
         * Invoked if an installation is reset.
         *
         * @param instrumentation      The instrumentation on which the class file transformer is installed.
         * @param classFileTransformer The class file transformer that is being installed.
         */
        void onReset(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer);

        /**
         * Invoked before a warump is executed.
         *
         * @param types                The types that are used for the warmup.
         * @param classFileTransformer The class file transformer that is warmed up.
         */
        void onBeforeWarmUp(Set<Class<?>> types, ResettableClassFileTransformer classFileTransformer);

        /**
         * Invoked when a class yields an unexpected error that is not catched by the listener.
         *
         * @param type                 The type that caused the error.
         * @param classFileTransformer The class file transformer that is warmed up.
         * @param throwable            The throwable that represents the error.
         */
        void onWarmUpError(Class<?> type, ResettableClassFileTransformer classFileTransformer, Throwable throwable);

        /**
         * Invoked after a warump is executed.
         *
         * @param types                The types that are used for the warmup mapped to their transformed byte code
         *                             or {@code null} if the type was not transformed or failed to transform.
         * @param classFileTransformer The class file transformer that is warmed up.
         * @param transformed          {@code true} if at least one class caused an actual transformation.
         */
        void onAfterWarmUp(Map<Class<?>, byte[]> types, ResettableClassFileTransformer classFileTransformer, boolean transformed);

        /**
         * A non-operational listener that does not do anything.
         */
        enum NoOp implements InstallationListener {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public void onBeforeInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Throwable onError(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onReset(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onBeforeWarmUp(Set<Class<?>> types, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onWarmUpError(Class<?> type, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onAfterWarmUp(Map<Class<?>, byte[]> types, ResettableClassFileTransformer classFileTransformer, boolean transformed) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A listener that suppresses any installation error.
         */
        enum ErrorSuppressing implements InstallationListener {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public void onBeforeInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Throwable onError(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onReset(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onBeforeWarmUp(Set<Class<?>> types, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onWarmUpError(Class<?> type, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onAfterWarmUp(Map<Class<?>, byte[]> types, ResettableClassFileTransformer classFileTransformer, boolean transformed) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An adapter implementation for an installation listener that serves as a convenience.
         */
        abstract class Adapter implements InstallationListener {

            public void onBeforeInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Throwable onError(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onReset(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onBeforeWarmUp(Set<Class<?>> types, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onWarmUpError(Class<?> type, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onAfterWarmUp(Map<Class<?>, byte[]> types, ResettableClassFileTransformer classFileTransformer, boolean transformed) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * This installation listener prints the status of any installation to a {@link PrintStream}.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class StreamWriting implements InstallationListener {

            /**
             * The prefix prepended to any message written.
             */
            protected static final String PREFIX = "[Byte Buddy]";

            /**
             * The print stream to write to.
             */
            private final PrintStream printStream;

            /**
             * Creates a new stream writing installation listener.
             *
             * @param printStream The print stream to write to.
             */
            public StreamWriting(PrintStream printStream) {
                this.printStream = printStream;
            }

            public static InstallationListener toSystemOut() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static InstallationListener toSystemError() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onBeforeInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Throwable onError(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onReset(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onBeforeWarmUp(Set<Class<?>> types, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onWarmUpError(Class<?> type, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onAfterWarmUp(Map<Class<?>, byte[]> types, ResettableClassFileTransformer classFileTransformer, boolean transformed) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A compound installation listener.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Compound implements InstallationListener {

            /**
             * The installation listeners to notify.
             */
            private final List<InstallationListener> installationListeners;

            /**
             * Creates a new compound listener.
             *
             * @param installationListener The installation listeners to notify.
             */
            public Compound(InstallationListener... installationListener) {
                this(Arrays.asList(installationListener));
            }

            /**
             * Creates a new compound listener.
             *
             * @param installationListeners The installation listeners to notify.
             */
            public Compound(List<? extends InstallationListener> installationListeners) {
                this.installationListeners = new ArrayList<InstallationListener>();
                for (InstallationListener installationListener : installationListeners) {
                    if (installationListener instanceof Compound) {
                        this.installationListeners.addAll(((Compound) installationListener).installationListeners);
                    } else if (!(installationListener instanceof NoOp)) {
                        this.installationListeners.add(installationListener);
                    }
                }
            }

            public void onBeforeInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Throwable onError(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onReset(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onBeforeWarmUp(Set<Class<?>> types, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onWarmUpError(Class<?> type, ResettableClassFileTransformer classFileTransformer, Throwable throwable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void onAfterWarmUp(Map<Class<?>, byte[]> types, ResettableClassFileTransformer classFileTransformer, boolean transformed) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * This strategy determines how the provided class file buffer is used.
     */
    interface ClassFileBufferStrategy {

        /**
         * Resolves a class file locator for the class file buffer that is provided to the class file transformer.
         *
         * @param name                 The instrumented type's binary name.
         * @param binaryRepresentation The instrumented type's binary representation.
         * @param classLoader          The instrumented type's class loader or {@code null} if the type is loaded by the bootstrap class loader.
         * @param module               The instrumented type's module or {@code null} if the current VM does not support modules.
         * @param protectionDomain     The instrumented type's protection domain or {@code null} if not available
         * @return An appropriate class file locator.
         */
        ClassFileLocator resolve(String name, byte[] binaryRepresentation, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain);

        /**
         * Resolves the type pool for a given type name by the supplied {@link PoolStrategy}.
         *
         * @param poolStrategy     The pool strategy to use.
         * @param classFileLocator The class file locator to use.
         * @param classLoader      The class loader to use.
         * @param name             The name of the type for which the type pool is resolved.
         * @return A suitable type pool.
         */
        TypePool typePool(PoolStrategy poolStrategy, ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name);

        /**
         * An implementation of default class file buffer strategy.
         */
        enum Default implements ClassFileBufferStrategy {

            /**
             * A class file buffer strategy that retains the original class file buffer.
             */
            RETAINING {

                public ClassFileLocator resolve(String name, byte[] binaryRepresentation, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypePool typePool(PoolStrategy poolStrategy, ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * <p>
             * A class file buffer strategy that discards the original class file buffer.
             * </p>
             * <p>
             * <b>Warning</b>: This strategy discards any changes that were applied by previous Java agents.
             * </p>
             */
            DISCARDING {

                public ClassFileLocator resolve(String name, byte[] binaryRepresentation, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypePool typePool(PoolStrategy poolStrategy, ClassFileLocator classFileLocator, @MaybeNull ClassLoader classLoader, String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

        }
    }

    /**
     * A decorator that allows to change the class file transformer that is registered.
     */
    interface TransformerDecorator {

        /**
         * Decorates the applied class file transformer.
         *
         * @param classFileTransformer The original transformer created by the agent builder.
         * @return The class file transformer that is actually being registered.
         */
        ResettableClassFileTransformer decorate(ResettableClassFileTransformer classFileTransformer);

        /**
         * A transformer decorator that retains the original transformer.
         */
        enum NoOp implements TransformerDecorator {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public ResettableClassFileTransformer decorate(ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * Wraps a class file transformer to become substitutable.
         */
        enum ForSubstitution implements TransformerDecorator {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public ResettableClassFileTransformer decorate(ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A compound transformer decorator.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Compound implements TransformerDecorator {

            /**
             * The listeners to invoke.
             */
            private final List<TransformerDecorator> transformerDecorators;

            /**
             * Creates a new compound transformer decorator.
             *
             * @param transformerDecorator The transformer decorators to add.
             */
            public Compound(TransformerDecorator... transformerDecorator) {
                this(Arrays.asList(transformerDecorator));
            }

            /**
             * Creates a new compound listener.
             *
             * @param transformerDecorators The transformerDecorators to invoke.
             */
            public Compound(List<? extends TransformerDecorator> transformerDecorators) {
                this.transformerDecorators = new ArrayList<TransformerDecorator>();
                for (TransformerDecorator transformerDecorator : transformerDecorators) {
                    if (transformerDecorator instanceof Compound) {
                        this.transformerDecorators.addAll(((Compound) transformerDecorator).transformerDecorators);
                    } else if (!(transformerDecorator instanceof NoOp)) {
                        this.transformerDecorators.add(transformerDecorator);
                    }
                }
            }

            public ResettableClassFileTransformer decorate(ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * <p>
     * A redefinition strategy regulates how already loaded classes are modified by a built agent.
     * </p>
     * <p>
     * <b>Important</b>: Most JVMs do not support changes of a class's structure after a class was already
     * loaded. Therefore, it is typically required that this class file transformer was built while enabling
     * {@link AgentBuilder#disableClassFormatChanges()}.
     * </p>
     */
    enum RedefinitionStrategy {

        /**
         * Disables redefinition such that already loaded classes are not affected by the agent.
         */
        DISABLED(false, false) {

            @Override
            public void apply(Instrumentation instrumentation, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, DiscoveryStrategy discoveryStrategy, LambdaInstrumentationStrategy lambdaInstrumentationStrategy, AgentBuilder.Listener listener, Listener redefinitionListener, RawMatcher matcher, BatchAllocator redefinitionBatchAllocator, CircularityLock circularityLock) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected void check(Instrumentation instrumentation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected Collector make(PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, AgentBuilder.Listener listener, RawMatcher matcher, CircularityLock circularityLock) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * <p>
         * Applies a <b>redefinition</b> to all classes that are already loaded and that would have been transformed if
         * the built agent was registered before they were loaded. The created {@link ClassFileTransformer} is <b>not</b>
         * registered for applying retransformations.
         * </p>
         * <p>
         * Using this strategy, a redefinition is applied as a single transformation request. This means that a single illegal
         * redefinition of a class causes the entire redefinition attempt to fail.
         * </p>
         * <p>
         * <b>Note</b>: When applying a redefinition, it is normally required to use a {@link TypeStrategy} that applies
         * a redefinition instead of rebasing classes such as {@link TypeStrategy.Default#REDEFINE}. Also, consider
         * the constraints given by this type strategy.
         * </p>
         */
        REDEFINITION(true, false) {

            @Override
            protected void check(Instrumentation instrumentation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected Collector make(PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, AgentBuilder.Listener listener, RawMatcher matcher, CircularityLock circularityLock) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * <p>
         * Applies a <b>retransformation</b> to all classes that are already loaded and that would have been transformed if
         * the built agent was registered before they were loaded. The created {@link ClassFileTransformer} is registered
         * for applying retransformations.
         * </p>
         * <p>
         * Using this strategy, a retransformation is applied as a single transformation request. This means that a single illegal
         * retransformation of a class causes the entire retransformation attempt to fail.
         * </p>
         * <p>
         * <b>Note</b>: When applying a retransformation, it is normally required to use a {@link TypeStrategy} that applies
         * a redefinition instead of rebasing classes such as {@link TypeStrategy.Default#REDEFINE}. Also, consider
         * the constraints given by this type strategy.
         * </p>
         */
        RETRANSFORMATION(true, true) {

            @Override
            protected void check(Instrumentation instrumentation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected Collector make(PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, AgentBuilder.Listener listener, RawMatcher matcher, CircularityLock circularityLock) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        /**
         * A dispatcher to use for interacting with the instrumentation API.
         */
        protected static final Dispatcher DISPATCHER = Default.doPrivileged(JavaDispatcher.of(Dispatcher.class));

        /**
         * Indicates that this redefinition strategy is enabled.
         */
        private final boolean enabled;

        /**
         * {@code true} if this strategy applies retransformation.
         */
        private final boolean retransforming;

        /**
         * Creates a new redefinition strategy.
         *
         * @param enabled        {@code true} if this strategy is enabled.
         * @param retransforming {@code true} if this strategy applies retransformation.
         */
        RedefinitionStrategy(boolean enabled, boolean retransforming) {
            this.enabled = enabled;
            this.retransforming = retransforming;
        }

        protected boolean isRetransforming() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Checks if this strategy can be applied to the supplied instrumentation instance.
         *
         * @param instrumentation The instrumentation instance to validate.
         */
        protected abstract void check(Instrumentation instrumentation);

        protected boolean isEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Creates a collector instance that is responsible for collecting loaded classes for potential retransformation.
         *
         * @param poolStrategy        The pool strategy to use.
         * @param locationStrategy    The location strategy to use.
         * @param descriptionStrategy The description strategy for resolving type descriptions for types.
         * @param fallbackStrategy    The fallback strategy to apply.
         * @param listener            The listener to notify on transformations.
         * @param matcher             The matcher to identify what types to redefine.
         * @param circularityLock     The circularity lock to use.
         * @return A new collector for collecting already loaded classes for transformation.
         */
        protected abstract Collector make(PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, AgentBuilder.Listener listener, RawMatcher matcher, CircularityLock circularityLock);

        protected void apply(Instrumentation instrumentation, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, DiscoveryStrategy redefinitionDiscoveryStrategy, LambdaInstrumentationStrategy lambdaInstrumentationStrategy, AgentBuilder.Listener listener, Listener redefinitionListener, RawMatcher matcher, BatchAllocator redefinitionBatchAllocator, CircularityLock circularityLock) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A batch allocator which is responsible for applying a redefinition in a batches. A class redefinition or
         * retransformation can be a time-consuming operation rendering a JVM non-responsive. In combination with a
         * a {@link RedefinitionStrategy.Listener}, it is also possible to apply pauses between batches to distribute
         * the load of a retransformation over time.
         */
        public interface BatchAllocator {

            /**
             * The index of the first batch.
             */
            int FIRST_BATCH = 0;

            /**
             * Splits a list of types to be retransformed into separate batches.
             *
             * @param types A list of types which should be retransformed.
             * @return An iterable of retransformations within a batch.
             */
            Iterable<? extends List<Class<?>>> batch(List<Class<?>> types);

            /**
             * A batch allocator that includes all types in a single batch.
             */
            enum ForTotal implements BatchAllocator {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Iterable<? extends List<Class<?>>> batch(List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A batch allocator that creates chunks with a fixed size as batch jobs.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForFixedSize implements BatchAllocator {

                /**
                 * The size of each chunk.
                 */
                private final int size;

                /**
                 * Creates a new batch allocator that creates fixed-sized chunks.
                 *
                 * @param size The size of each chunk.
                 */
                protected ForFixedSize(int size) {
                    this.size = size;
                }

                public static BatchAllocator ofSize(int size) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> batch(List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A batch allocator that groups all batches by discriminating types using a type matcher.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForMatchedGrouping implements BatchAllocator {

                /**
                 * The type matchers to apply.
                 */
                private final Collection<? extends ElementMatcher<? super TypeDescription>> matchers;

                /**
                 * Creates a new batch allocator that groups all batches by discriminating types using a type matcher. All batches
                 * are applied in their application order with any unmatched type being included in the last batch.
                 *
                 * @param matcher The type matchers to apply in their application order.
                 */
                @SafeVarargsPlugin.Enhance
                // In absence of @SafeVarargs
                @SuppressWarnings("unchecked")
                public ForMatchedGrouping(ElementMatcher<? super TypeDescription>... matcher) {
                    this(new LinkedHashSet<ElementMatcher<? super TypeDescription>>(Arrays.asList(matcher)));
                }

                /**
                 * Creates a new batch allocator that groups all batches by discriminating types using a type matcher. All batches
                 * are applied in their application order with any unmatched type being included in the last batch.
                 *
                 * @param matchers The type matchers to apply in their application order.
                 */
                public ForMatchedGrouping(Collection<? extends ElementMatcher<? super TypeDescription>> matchers) {
                    this.matchers = matchers;
                }

                public BatchAllocator withMinimum(int threshold) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public BatchAllocator withMaximum(int threshold) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public BatchAllocator withinRange(int minimum, int maximum) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> batch(List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A slicing batch allocator that assures that any batch is within a certain size range.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Slicing implements BatchAllocator {

                /**
                 * The minimum size of each slice.
                 */
                private final int minimum;

                /**
                 * The maximum size of each slice.
                 */
                private final int maximum;

                /**
                 * The delegate batch allocator.
                 */
                private final BatchAllocator batchAllocator;

                /**
                 * Creates a new slicing batch allocator.
                 *
                 * @param minimum        The minimum size of each slice.
                 * @param maximum        The maximum size of each slice.
                 * @param batchAllocator The delegate batch allocator.
                 */
                protected Slicing(int minimum, int maximum, BatchAllocator batchAllocator) {
                    this.minimum = minimum;
                    this.maximum = maximum;
                    this.batchAllocator = batchAllocator;
                }

                public static BatchAllocator withMinimum(int minimum, BatchAllocator batchAllocator) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static BatchAllocator withMaximum(int maximum, BatchAllocator batchAllocator) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static BatchAllocator withinRange(int minimum, int maximum, BatchAllocator batchAllocator) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> batch(List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An iterable that slices batches into parts of a minimum and maximum size.
                 */
                protected static class SlicingIterable implements Iterable<List<Class<?>>> {

                    /**
                     * The minimum size of any slice.
                     */
                    private final int minimum;

                    /**
                     * The maximum size of any slice.
                     */
                    private final int maximum;

                    /**
                     * The delegate iterable.
                     */
                    private final Iterable<? extends List<Class<?>>> iterable;

                    /**
                     * Creates a new slicing iterable.
                     *
                     * @param minimum  The minimum size of any slice.
                     * @param maximum  The maximum size of any slice.
                     * @param iterable The delegate iterable.
                     */
                    protected SlicingIterable(int minimum, int maximum, Iterable<? extends List<Class<?>>> iterable) {
                        this.minimum = minimum;
                        this.maximum = maximum;
                        this.iterable = iterable;
                    }

                    public Iterator<List<Class<?>>> iterator() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * An iterator that slices batches into parts of a minimum and maximum size.
                     */
                    protected static class SlicingIterator implements Iterator<List<Class<?>>> {

                        /**
                         * The minimum size of any slice.
                         */
                        private final int minimum;

                        /**
                         * The maximum size of any slice.
                         */
                        private final int maximum;

                        /**
                         * The delegate iterator.
                         */
                        private final Iterator<? extends List<Class<?>>> iterator;

                        /**
                         * A buffer containing all types that surpassed the maximum.
                         */
                        private List<Class<?>> buffer;

                        /**
                         * Creates a new slicing iterator.
                         *
                         * @param minimum  The minimum size of any slice.
                         * @param maximum  The maximum size of any slice.
                         * @param iterator The delegate iterator.
                         */
                        protected SlicingIterator(int minimum, int maximum, Iterator<? extends List<Class<?>>> iterator) {
                            this.minimum = minimum;
                            this.maximum = maximum;
                            this.iterator = iterator;
                            buffer = new ArrayList<Class<?>>();
                        }

                        public boolean hasNext() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public List<Class<?>> next() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public void remove() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }

            /**
             * A partitioning batch allocator that splits types for redefinition into a fixed amount of parts.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Partitioning implements BatchAllocator {

                /**
                 * The amount of batches to generate.
                 */
                private final int parts;

                /**
                 * Creates a new batch allocator that splits types for redefinition into a fixed amount of parts.
                 *
                 * @param parts The amount of parts to create.
                 */
                protected Partitioning(int parts) {
                    this.parts = parts;
                }

                public static BatchAllocator of(int parts) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> batch(List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A listener to be applied during a redefinition.
         */
        public interface Listener {

            /**
             * Invoked before applying a batch.
             *
             * @param index A running index of the batch starting at {@code 0}.
             * @param batch The types included in this batch.
             * @param types All types included in the redefinition.
             */
            void onBatch(int index, List<Class<?>> batch, List<Class<?>> types);

            /**
             * Invoked upon an error during a batch. This method is not invoked if the failure handler handled this error.
             *
             * @param index     A running index of the batch starting at {@code 0}.
             * @param batch     The types included in this batch.
             * @param throwable The throwable that caused this invocation.
             * @param types     All types included in the redefinition.
             * @return A set of classes which should be attempted to be redefined. Typically, this should be a subset of the classes
             * contained in {@code batch} but not all classes.
             */
            Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types);

            /**
             * Invoked upon completion of all batches.
             *
             * @param amount   The total amount of batches that were executed.
             * @param types    All types included in the redefinition.
             * @param failures A mapping of batch types to their unhandled failures.
             */
            void onComplete(int amount, List<Class<?>> types, Map<List<Class<?>>, Throwable> failures);

            /**
             * A non-operational listener.
             */
            enum NoOp implements Listener {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public void onBatch(int index, List<Class<?>> batch, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(int amount, List<Class<?>> types, Map<List<Class<?>>, Throwable> failures) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A listener that invokes {@link Thread#yield()} prior to every batch but the first batch.
             */
            enum Yielding implements Listener {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public void onBatch(int index, List<Class<?>> batch, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(int amount, List<Class<?>> types, Map<List<Class<?>>, Throwable> failures) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A listener that halts a retransformation process upon an exception.
             */
            enum ErrorEscalating implements Listener {

                /**
                 * A listener that fails the retransformation upon the first failed retransformation of a batch.
                 */
                FAIL_FAST {

                    public Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onComplete(int amount, List<Class<?>> types, Map<List<Class<?>>, Throwable> failures) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A listener that fails the retransformation after all batches were executed if any error occurred.
                 */
                FAIL_LAST {

                    public Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onComplete(int amount, List<Class<?>> types, Map<List<Class<?>>, Throwable> failures) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ;

                public void onBatch(int index, List<Class<?>> batch, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A listener adapter that offers non-operational implementations of all listener methods.
             */
            @HashCodeAndEqualsPlugin.Enhance
            abstract class Adapter implements Listener {

                public void onBatch(int index, List<Class<?>> batch, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(int amount, List<Class<?>> types, Map<List<Class<?>>, Throwable> failures) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * <p>
             * A batch reallocator allows to split up a failed retransformation into additional batches which are reenqueed to the
             * current retransformation process. To do so, any batch with at least to classes is rerouted through a {@link BatchAllocator}
             * which is responsible for regrouping the classes that failed to be retransformed into new batches.
             * </p>
             * <p>
             * <b>Important</b>: To avoid endless looping over classes that cannot be successfully retransformed, the supplied batch
             * allocator must not resubmit batches that previously failed as an identical outcome is likely.
             * </p>
             */
            @HashCodeAndEqualsPlugin.Enhance
            class BatchReallocator extends Adapter {

                /**
                 * The batch allocator to use for reallocating failed batches.
                 */
                private final BatchAllocator batchAllocator;

                /**
                 * Creates a new batch reallocator.
                 *
                 * @param batchAllocator The batch allocator to use for reallocating failed batches.
                 */
                public BatchReallocator(BatchAllocator batchAllocator) {
                    this.batchAllocator = batchAllocator;
                }

                public static Listener splitting() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A listener that invokes {@link Thread#sleep(long)} prior to every batch but the first batch.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Pausing extends Adapter {

                /**
                 * The time to sleep in milliseconds between every two batches.
                 */
                private final long value;

                /**
                 * Creates a new pausing listener.
                 *
                 * @param value The time to sleep in milliseconds between every two batches.
                 */
                protected Pausing(long value) {
                    this.value = value;
                }

                public static Listener of(long value, TimeUnit timeUnit) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void onBatch(int index, List<Class<?>> batch, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A listener that writes events to a {@link PrintStream}.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class StreamWriting implements Listener {

                /**
                 * The print stream to write any events to.
                 */
                private final PrintStream printStream;

                /**
                 * Creates a new stream writing listener.
                 *
                 * @param printStream The print stream to write any events to.
                 */
                public StreamWriting(PrintStream printStream) {
                    this.printStream = printStream;
                }

                public static Listener toSystemOut() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static Listener toSystemError() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onBatch(int index, List<Class<?>> batch, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(int amount, List<Class<?>> types, Map<List<Class<?>>, Throwable> failures) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A compound listener that delegates events to several listeners.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Compound implements Listener {

                /**
                 * The listeners to invoke.
                 */
                private final List<Listener> listeners;

                /**
                 * Creates a new compound listener.
                 *
                 * @param listener The listeners to invoke.
                 */
                public Compound(Listener... listener) {
                    this(Arrays.asList(listener));
                }

                /**
                 * Creates a new compound listener.
                 *
                 * @param listeners The listeners to invoke.
                 */
                public Compound(List<? extends Listener> listeners) {
                    this.listeners = new ArrayList<Listener>();
                    for (Listener listener : listeners) {
                        if (listener instanceof Compound) {
                            this.listeners.addAll(((Compound) listener).listeners);
                        } else if (!(listener instanceof NoOp)) {
                            this.listeners.add(listener);
                        }
                    }
                }

                public void onBatch(int index, List<Class<?>> batch, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterable<? extends List<Class<?>>> onError(int index, List<Class<?>> batch, Throwable throwable, List<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete(int amount, List<Class<?>> types, Map<List<Class<?>>, Throwable> failures) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A compound iterable.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class CompoundIterable implements Iterable<List<Class<?>>> {

                    /**
                     * The iterables to consider.
                     */
                    private final List<Iterable<? extends List<Class<?>>>> iterables;

                    /**
                     * Creates a compound iterable.
                     *
                     * @param iterables The iterables to consider.
                     */
                    protected CompoundIterable(List<Iterable<? extends List<Class<?>>>> iterables) {
                        this.iterables = iterables;
                    }

                    public Iterator<List<Class<?>>> iterator() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A compound iterator that combines several iterables.
                     */
                    protected static class CompoundIterator implements Iterator<List<Class<?>>> {

                        /**
                         * The current iterator or {@code null} if no such iterator is defined.
                         */
                        @MaybeNull
                        private Iterator<? extends List<Class<?>>> current;

                        /**
                         * A backlog of iterables to still consider.
                         */
                        private final List<Iterable<? extends List<Class<?>>>> backlog;

                        /**
                         * Creates a compound iterator.
                         *
                         * @param iterables The iterables to consider.
                         */
                        protected CompoundIterator(List<Iterable<? extends List<Class<?>>>> iterables) {
                            backlog = iterables;
                            forward();
                        }

                        public boolean hasNext() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public List<Class<?>> next() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        /**
                         * Forwards the iterator to the next relevant iterable.
                         */
                        private void forward() {
                            while ((current == null || !current.hasNext()) && !backlog.isEmpty()) {
                                current = backlog.remove(0).iterator();
                            }
                        }

                        public void remove() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }
        }

        /**
         * A strategy for discovering types to redefine.
         */
        public interface DiscoveryStrategy {

            /**
             * Resolves an iterable of types to retransform. Types might be loaded during a previous retransformation which might require
             * multiple passes for a retransformation.
             *
             * @param instrumentation The instrumentation instance used for the redefinition.
             * @return An iterable of types to consider for retransformation.
             */
            Iterable<Iterable<Class<?>>> resolve(Instrumentation instrumentation);

            /**
             * A discovery strategy that considers all loaded types supplied by {@link Instrumentation#getAllLoadedClasses()}.
             */
            enum SinglePass implements DiscoveryStrategy {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Iterable<Iterable<Class<?>>> resolve(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A discovery strategy that considers all loaded types supplied by {@link Instrumentation#getAllLoadedClasses()}. For each reiteration,
             * this strategy checks if additional types were loaded after the previously supplied types. Doing so, types that were loaded during
             * instrumentations can be retransformed as such types are not passed to any class file transformer.
             */
            enum Reiterating implements DiscoveryStrategy {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Iterable<Iterable<Class<?>>> resolve(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An iterable that returns any loaded types and checks if any additional types were loaded during the last instrumentation.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class ReiteratingIterable implements Iterable<Iterable<Class<?>>> {

                    /**
                     * The instrumentation instance to use.
                     */
                    private final Instrumentation instrumentation;

                    /**
                     * Creates a new reiterating iterable.
                     *
                     * @param instrumentation The instrumentation instance to use.
                     */
                    protected ReiteratingIterable(Instrumentation instrumentation) {
                        this.instrumentation = instrumentation;
                    }

                    public Iterator<Iterable<Class<?>>> iterator() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A reiterating iterator that considers types that were loaded during an instrumentation.
                 */
                protected static class ReiteratingIterator implements Iterator<Iterable<Class<?>>> {

                    /**
                     * The instrumentation instance to use.
                     */
                    private final Instrumentation instrumentation;

                    /**
                     * A set containing all previously discovered types.
                     */
                    private final Set<Class<?>> processed;

                    /**
                     * The current list of types or {@code null} if the current list of types is not prepared.
                     */
                    @MaybeNull
                    private List<Class<?>> types;

                    /**
                     * Creates a new reiterating iterator.
                     *
                     * @param instrumentation The instrumentation instance to use.
                     */
                    protected ReiteratingIterator(Instrumentation instrumentation) {
                        this.instrumentation = instrumentation;
                        processed = new HashSet<Class<?>>();
                    }

                    public boolean hasNext() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Iterable<Class<?>> next() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void remove() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * <p>
                 * A discovery strategy that simplifies the application of {@link Reiterating} by assuming that the
                 * loaded classes that are returned by {@link Instrumentation#getAllLoadedClasses()} are always
                 * returned in the same order.
                 * </p>
                 * <p>
                 * <b>Important</b>: While this increases the performance of reiteration, it relies on an implementation
                 * detail of the JVM. Also, this strategy does not consider the possibility of classes being unloaded
                 * during reiteration. For these reasons, this strategy has to be used with care!
                 * </p>
                 */
                public enum WithSortOrderAssumption implements DiscoveryStrategy {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public Iterable<Iterable<Class<?>>> resolve(Instrumentation instrumentation) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * An iterable that reiterates over an array of loaded classes by the previously observed length.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    protected static class OrderedReiteratingIterable implements Iterable<Iterable<Class<?>>> {

                        /**
                         * The instrumentation instance to use.
                         */
                        private final Instrumentation instrumentation;

                        /**
                         * Creates a new reiterating iterable.
                         *
                         * @param instrumentation The instrumentation instance to use.
                         */
                        protected OrderedReiteratingIterable(Instrumentation instrumentation) {
                            this.instrumentation = instrumentation;
                        }

                        public Iterator<Iterable<Class<?>>> iterator() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * An iterator that reiterates over an array of loaded classes by the previously observed length.
                     */
                    protected static class OrderedReiteratingIterator implements Iterator<Iterable<Class<?>>> {

                        /**
                         * The instrumentation instance to use.
                         */
                        private final Instrumentation instrumentation;

                        /**
                         * The length of the last known array of known classes.
                         */
                        private int index;

                        /**
                         * The current list of types or {@code null} if the current list of types is not prepared.
                         */
                        @MaybeNull
                        private List<Class<?>> types;

                        /**
                         * Creates a new reiterating iterator.
                         *
                         * @param instrumentation The instrumentation instance to use.
                         */
                        protected OrderedReiteratingIterator(Instrumentation instrumentation) {
                            this.instrumentation = instrumentation;
                            index = 0;
                        }

                        public boolean hasNext() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Iterable<Class<?>> next() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public void remove() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }

            /**
             * An explicit discovery strategy that only attempts the redefinition of specific types.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Explicit implements DiscoveryStrategy {

                /**
                 * The types to redefine.
                 */
                private final Set<Class<?>> types;

                /**
                 * Creates a new explicit discovery strategy.
                 *
                 * @param type The types to redefine.
                 */
                public Explicit(Class<?>... type) {
                    this(new LinkedHashSet<Class<?>>(Arrays.asList(type)));
                }

                /**
                 * Creates a new explicit discovery strategy.
                 *
                 * @param types The types to redefine.
                 */
                public Explicit(Set<Class<?>> types) {
                    this.types = types;
                }

                public Iterable<Iterable<Class<?>>> resolve(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A resubmission scheduler is responsible for scheduling a job that is resubmitting unloaded types that failed during retransformation.
         */
        public interface ResubmissionScheduler {

            /**
             * Checks if this scheduler is currently available.
             *
             * @return {@code true} if this scheduler is alive.
             */
            boolean isAlive();

            /**
             * Schedules a resubmission job for regular application.
             *
             * @param job The job to schedule.
             * @return A cancelable that is canceled upon resetting the corresponding class file transformer.
             */
            Cancelable schedule(Runnable job);

            /**
             * A cancelable allows to discontinue a resubmission job.
             */
            interface Cancelable {

                /**
                 * Cancels this resubmission job.
                 */
                void cancel();

                /**
                 * A non-operational cancelable.
                 */
                enum NoOp implements Cancelable {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public void cancel() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A cancelable for a {@link Future}.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForFuture implements Cancelable {

                    /**
                     * The future to cancel upon cancellation of this instance.
                     */
                    private final Future<?> future;

                    /**
                     * Creates a cancelable for a future.
                     *
                     * @param future The future to cancel upon cancellation of this instance.
                     */
                    public ForFuture(Future<?> future) {
                        this.future = future;
                    }

                    public void cancel() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A resubmission scheduler that does not apply any scheduling.
             */
            enum NoOp implements ResubmissionScheduler {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public boolean isAlive() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Cancelable schedule(Runnable job) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A resubmission scheduler that schedules jobs at a fixed rate.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class AtFixedRate implements ResubmissionScheduler {

                /**
                 * The executor service to schedule to.
                 */
                private final ScheduledExecutorService scheduledExecutorService;

                /**
                 * The time interval between schedulings.
                 */
                private final long time;

                /**
                 * The time's time unit.
                 */
                private final TimeUnit timeUnit;

                /**
                 * Creates a new resubmission scheduler which schedules executions at a fixed rate.
                 *
                 * @param scheduledExecutorService The executor service to schedule to.
                 * @param time                     The time interval between schedulings.
                 * @param timeUnit                 The time's time unit.
                 */
                public AtFixedRate(ScheduledExecutorService scheduledExecutorService, long time, TimeUnit timeUnit) {
                    this.scheduledExecutorService = scheduledExecutorService;
                    this.time = time;
                    this.timeUnit = timeUnit;
                }

                public boolean isAlive() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Cancelable schedule(Runnable job) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A resubmission scheduler that schedules jobs with a fixed delay.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class WithFixedDelay implements ResubmissionScheduler {

                /**
                 * The executor service to schedule to.
                 */
                private final ScheduledExecutorService scheduledExecutorService;

                /**
                 * The time interval to pause between completed jobs.
                 */
                private final long time;

                /**
                 * The time's time unit.
                 */
                private final TimeUnit timeUnit;

                /**
                 * Creates a new resubmission scheduler with a fixed delay between job executions.
                 *
                 * @param scheduledExecutorService The executor service to schedule to.
                 * @param time                     The time interval to pause between completed jobs.
                 * @param timeUnit                 The time's time unit.
                 */
                public WithFixedDelay(ScheduledExecutorService scheduledExecutorService, long time, TimeUnit timeUnit) {
                    this.scheduledExecutorService = scheduledExecutorService;
                    this.time = time;
                    this.timeUnit = timeUnit;
                }

                public boolean isAlive() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Cancelable schedule(Runnable job) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A resubmission strategy is responsible for enabling resubmission of types that failed to resubmit.
         */
        protected interface ResubmissionStrategy {

            /**
             * Invoked upon installation of an agent builder.
             *
             * @param instrumentation            The instrumentation instance to use.
             * @param poolStrategy               The pool strategy to use.
             * @param locationStrategy           The location strategy to use.
             * @param descriptionStrategy        The description strategy to use.
             * @param fallbackStrategy           The fallback strategy to use.
             * @param listener                   The listener to use.
             * @param installationListener       The installation listener to use.
             * @param circularityLock            The circularity lock to use.
             * @param matcher                    The matcher to apply for analyzing if a type is to be resubmitted.
             * @param redefinitionStrategy       The redefinition strategy to use.
             * @param redefinitionBatchAllocator The batch allocator to use.
             * @param redefinitionBatchListener  The batch listener to notify.
             * @return A potentially modified listener to apply.
             */
            Installation apply(Instrumentation instrumentation, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, AgentBuilder.Listener listener, InstallationListener installationListener, CircularityLock circularityLock, RawMatcher matcher, RedefinitionStrategy redefinitionStrategy, RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator, RedefinitionStrategy.Listener redefinitionBatchListener);

            /**
             * A disabled resubmission strategy.
             */
            enum Disabled implements ResubmissionStrategy {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Installation apply(Instrumentation instrumentation, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, AgentBuilder.Listener listener, InstallationListener installationListener, CircularityLock circularityLock, RawMatcher matcher, RedefinitionStrategy redefinitionStrategy, RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator, RedefinitionStrategy.Listener redefinitionBatchListener) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An enabled resubmission strategy.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Enabled implements ResubmissionStrategy {

                /**
                 * A scheduler that is responsible for resubmission of types.
                 */
                private final ResubmissionScheduler resubmissionScheduler;

                /**
                 * A matcher to determine resubmissions on errors.
                 */
                private final RedefinitionListenable.ResubmissionOnErrorMatcher resubmissionOnErrorMatcher;

                /**
                 * A matcher to determine resubmissions without errors.
                 */
                private final RedefinitionListenable.ResubmissionImmediateMatcher resubmissionImmediateMatcher;

                /**
                 * Creates a new enabled resubmission strategy.
                 *
                 * @param resubmissionScheduler        A scheduler that is responsible for resubmission of types.
                 * @param resubmissionOnErrorMatcher   A matcher to determine resubmissions on errors.
                 * @param resubmissionImmediateMatcher A matcher to determine resubmissions without errors.
                 */
                protected Enabled(ResubmissionScheduler resubmissionScheduler, RedefinitionListenable.ResubmissionOnErrorMatcher resubmissionOnErrorMatcher, RedefinitionListenable.ResubmissionImmediateMatcher resubmissionImmediateMatcher) {
                    this.resubmissionScheduler = resubmissionScheduler;
                    this.resubmissionOnErrorMatcher = resubmissionOnErrorMatcher;
                    this.resubmissionImmediateMatcher = resubmissionImmediateMatcher;
                }

                public Installation apply(Instrumentation instrumentation, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, AgentBuilder.Listener listener, InstallationListener installationListener, CircularityLock circularityLock, RawMatcher matcher, RedefinitionStrategy redefinitionStrategy, RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator, RedefinitionStrategy.Listener redefinitionBatchListener) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A handler for resubmissions.
                 */
                protected static class Resubmitter extends AgentBuilder.Listener.Adapter implements ResubmissionEnforcer {

                    /**
                     * A matcher to determine resubmissions on errors.
                     */
                    private final RedefinitionListenable.ResubmissionOnErrorMatcher resubmissionOnErrorMatcher;

                    /**
                     * A matcher to determine resubmissions without errors.
                     */
                    private final RedefinitionListenable.ResubmissionImmediateMatcher resubmissionImmediateMatcher;

                    /**
                     * A map of class loaders to their types to resubmit.
                     */
                    private final ConcurrentMap<StorageKey, Set<String>> types;

                    /**
                     * Creates a new resubmitter.
                     *
                     * @param resubmissionOnErrorMatcher   A matcher to determine resubmissions on errors.
                     * @param resubmissionImmediateMatcher A matcher to determine resubmissions without errors.
                     * @param types                        A map of class loaders to their types to resubmit.
                     */
                    protected Resubmitter(RedefinitionListenable.ResubmissionOnErrorMatcher resubmissionOnErrorMatcher, RedefinitionListenable.ResubmissionImmediateMatcher resubmissionImmediateMatcher, ConcurrentMap<StorageKey, Set<String>> types) {
                        this.resubmissionOnErrorMatcher = resubmissionOnErrorMatcher;
                        this.resubmissionImmediateMatcher = resubmissionImmediateMatcher;
                        this.types = types;
                    }

                    @SuppressFBWarnings(value = "GC_UNRELATED_TYPES", justification = "Cross-comparison is intended.")
                    public void onError(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, boolean loaded, Throwable throwable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @SuppressFBWarnings(value = "GC_UNRELATED_TYPES", justification = "Cross-comparison is intended.")
                    public boolean isEnforced(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A set projection for a {@link ConcurrentHashMap}.
                     *
                     * @param <T> The element type of the set projection.
                     */
                    protected static class ConcurrentHashSet<T> extends AbstractSet<T> {

                        /**
                         * The delegate map.
                         */
                        private final ConcurrentMap<T, Boolean> delegate;

                        /**
                         * Creates a concurrent hash set.
                         */
                        protected ConcurrentHashSet() {
                            delegate = new ConcurrentHashMap<T, Boolean>();
                        }

                        @Override
                        public boolean add(T value) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        @Override
                        public boolean remove(Object value) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Iterator<T> iterator() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public int size() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A job that resubmits any matched type that previously failed during transformation.
                 */
                protected static class ResubmissionInstallationListener extends AgentBuilder.InstallationListener.Adapter implements Runnable {

                    /**
                     * The instrumentation instance to use.
                     */
                    private final Instrumentation instrumentation;

                    /**
                     * The resubmission scheduler to use.
                     */
                    private final ResubmissionScheduler resubmissionScheduler;

                    /**
                     * The location strategy to use.
                     */
                    private final LocationStrategy locationStrategy;

                    /**
                     * The pool strategy to use.
                     */
                    private final PoolStrategy poolStrategy;

                    /**
                     * The description strategy to use.
                     */
                    private final DescriptionStrategy descriptionStrategy;

                    /**
                     * The fallback strategy to use.
                     */
                    private final FallbackStrategy fallbackStrategy;

                    /**
                     * The listener to use.
                     */
                    private final AgentBuilder.Listener listener;

                    /**
                     * The circularity lock to use.
                     */
                    private final CircularityLock circularityLock;

                    /**
                     * The matcher to apply for analyzing if a type is to be resubmitted.
                     */
                    private final RawMatcher matcher;

                    /**
                     * The redefinition strategy to use.
                     */
                    private final RedefinitionStrategy redefinitionStrategy;

                    /**
                     * The batch allocator to use.
                     */
                    private final BatchAllocator redefinitionBatchAllocator;

                    /**
                     * The batch listener to notify.
                     */
                    private final Listener redefinitionBatchListener;

                    /**
                     * A map of class loaders to their types to resubmit.
                     */
                    private final ConcurrentMap<StorageKey, Set<String>> types;

                    /**
                     * This scheduler's cancelable or {@code null} if no cancelable was registered.
                     */
                    @MaybeNull
                    private volatile ResubmissionScheduler.Cancelable cancelable;

                    /**
                     * Creates a new resubmission job.
                     *
                     * @param resubmissionScheduler      The resubmission scheduler to use.
                     * @param instrumentation            The instrumentation instance to use.
                     * @param poolStrategy               The pool strategy to use.
                     * @param locationStrategy           The location strategy to use.
                     * @param descriptionStrategy        The description strategy to use.
                     * @param fallbackStrategy           The fallback strategy to use.
                     * @param listener                   The listener to use.
                     * @param circularityLock            The circularity lock to use.
                     * @param matcher                    The matcher to apply for analyzing if a type is to be resubmitted.
                     * @param redefinitionStrategy       The redefinition strategy to use.
                     * @param redefinitionBatchAllocator The batch allocator to use.
                     * @param redefinitionBatchListener  The batch listener to notify.
                     * @param types                      A map of class loaders to their types to resubmit.
                     */
                    protected ResubmissionInstallationListener(Instrumentation instrumentation, ResubmissionScheduler resubmissionScheduler, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, AgentBuilder.Listener listener, CircularityLock circularityLock, RawMatcher matcher, RedefinitionStrategy redefinitionStrategy, BatchAllocator redefinitionBatchAllocator, Listener redefinitionBatchListener, ConcurrentMap<StorageKey, Set<String>> types) {
                        this.instrumentation = instrumentation;
                        this.resubmissionScheduler = resubmissionScheduler;
                        this.poolStrategy = poolStrategy;
                        this.locationStrategy = locationStrategy;
                        this.descriptionStrategy = descriptionStrategy;
                        this.fallbackStrategy = fallbackStrategy;
                        this.listener = listener;
                        this.circularityLock = circularityLock;
                        this.matcher = matcher;
                        this.redefinitionStrategy = redefinitionStrategy;
                        this.redefinitionBatchAllocator = redefinitionBatchAllocator;
                        this.redefinitionBatchListener = redefinitionBatchListener;
                        this.types = types;
                    }

                    @Override
                    public void onInstall(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    public void onReset(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void run() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A key for a class loader that can only be used for looking up a preexisting value but avoids reference management.
                 */
                protected static class LookupKey {

                    /**
                     * The represented class loader.
                     */
                    @MaybeNull
                    private final ClassLoader classLoader;

                    /**
                     * The represented class loader's hash code or {@code 0} if this entry represents the bootstrap class loader.
                     */
                    private final int hashCode;

                    /**
                     * Creates a new lookup key.
                     *
                     * @param classLoader The represented class loader.
                     */
                    protected LookupKey(@MaybeNull ClassLoader classLoader) {
                        this.classLoader = classLoader;
                        hashCode = System.identityHashCode(classLoader);
                    }

                    @Override
                    public int hashCode() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @SuppressFBWarnings(value = "EQ_CHECK_FOR_OPERAND_NOT_COMPATIBLE_WITH_THIS", justification = "Cross-comparison is intended.")
                    public boolean equals(@MaybeNull Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A key for a class loader that only weakly references the class loader.
                 */
                protected static class StorageKey extends WeakReference<ClassLoader> {

                    /**
                     * The represented class loader's hash code or {@code 0} if this entry represents the bootstrap class loader.
                     */
                    private final int hashCode;

                    /**
                     * Creates a new storage key.
                     *
                     * @param classLoader The represented class loader or {@code null} for the bootstrap class loader.
                     */
                    protected StorageKey(@MaybeNull ClassLoader classLoader) {
                        super(classLoader);
                        hashCode = System.identityHashCode(classLoader);
                    }

                    protected boolean isBootstrapLoader() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    public int hashCode() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @SuppressFBWarnings(value = "EQ_CHECK_FOR_OPERAND_NOT_COMPATIBLE_WITH_THIS", justification = "Cross-comparison is intended.")
                    public boolean equals(@MaybeNull Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * Represents an installation of a resubmission strategy.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Installation {

                /**
                 * The listener to apply.
                 */
                private final AgentBuilder.Listener listener;

                /**
                 * The installation listener to apply.
                 */
                private final InstallationListener installationListener;

                /**
                 * The resubmission enforcer to apply.
                 */
                private final ResubmissionEnforcer resubmissionEnforcer;

                /**
                 * Creates a new installation.
                 *
                 * @param listener             The listener to apply.
                 * @param installationListener The installation listener to apply.
                 * @param resubmissionEnforcer The resubmission enforcer to apply.
                 */
                protected Installation(AgentBuilder.Listener listener, InstallationListener installationListener, ResubmissionEnforcer resubmissionEnforcer) {
                    this.listener = listener;
                    this.installationListener = installationListener;
                    this.resubmissionEnforcer = resubmissionEnforcer;
                }

                protected AgentBuilder.Listener getListener() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                protected InstallationListener getInstallationListener() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                protected ResubmissionEnforcer getResubmissionEnforcer() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A resubmission enforcer determines if a non-loaded class should be scheduled for resubmission or be treated upon first load.
         */
        protected interface ResubmissionEnforcer {

            /**
             * Returns {@code true} if a class should be scheduled for resubmission.
             *
             * @param typeName            The name of the instrumented class.
             * @param classLoader         The class loader of the instrumented class or {@code null} if the boot loader.
             * @param module              The module of the instrumented class or {@code null} if the module system is not supported.
             * @param classBeingRedefined The class to be redefined or {@code null} if the current type is loaded for the first time.
             * @return {@code true} if the class should be scheduled for resubmission.
             */
            boolean isEnforced(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined);

            /**
             * A resubmission enforcer that does not consider non-loaded classes.
             */
            enum Disabled implements ResubmissionEnforcer {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public boolean isEnforced(String typeName, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A dispatcher for interacting with the instrumentation API.
         */
        @JavaDispatcher.Proxied("java.lang.instrument.Instrumentation")
        protected interface Dispatcher {

            /**
             * Checks if the supplied type is modifiable.
             *
             * @param instrumentation The instrumentation instance available.
             * @param type            The type to check for modifiability.
             * @return {@code true} if the supplied type is modifiable.
             */
            boolean isModifiableClass(Instrumentation instrumentation, Class<?> type);

            /**
             * Checks if retransformation is supported for the supplied instrumentation instance.
             *
             * @param instrumentation The instrumentation instance available.
             * @return {@code true} if the supplied instance supports retransformation.
             */
            @JavaDispatcher.Defaults
            boolean isRetransformClassesSupported(Instrumentation instrumentation);

            /**
             * Retransforms the supplied classes.
             *
             * @param instrumentation The instrumentation instance to use for retransformation.
             * @param type            The types to retransform.
             * @throws UnmodifiableClassException If the supplied classes cannot be retransformed.
             */
            void retransformClasses(Instrumentation instrumentation, Class<?>[] type) throws UnmodifiableClassException;
        }

        /**
         * A collector is responsible for collecting classes that are to be considered for modification.
         */
        protected abstract static class Collector {

            /**
             * The matcher to identify what types to redefine.
             */
            private final RawMatcher matcher;

            /**
             * The pool strategy to use.
             */
            private final PoolStrategy poolStrategy;

            /**
             * The location strategy to use.
             */
            protected final LocationStrategy locationStrategy;

            /**
             * The description strategy for resolving type descriptions for types.
             */
            private final DescriptionStrategy descriptionStrategy;

            /**
             * The listener to notify on transformations.
             */
            protected final AgentBuilder.Listener listener;

            /**
             * The fallback strategy to apply.
             */
            private final FallbackStrategy fallbackStrategy;

            /**
             * The circularity lock to use.
             */
            protected final CircularityLock circularityLock;

            /**
             * All types that were collected for redefinition.
             */
            protected final List<Class<?>> types;

            /**
             * Creates a new collector.
             *
             * @param matcher             The matcher to identify what types to redefine.
             * @param poolStrategy        The pool strategy to use.
             * @param locationStrategy    The location strategy to use.
             * @param descriptionStrategy The description strategy for resolving type descriptions for types.
             * @param listener            The listener to notify on transformations.
             * @param fallbackStrategy    The fallback strategy to apply.
             * @param circularityLock     The circularity lock to use.
             */
            protected Collector(RawMatcher matcher, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, AgentBuilder.Listener listener, FallbackStrategy fallbackStrategy, CircularityLock circularityLock) {
                this.matcher = matcher;
                this.poolStrategy = poolStrategy;
                this.locationStrategy = locationStrategy;
                this.descriptionStrategy = descriptionStrategy;
                this.listener = listener;
                this.fallbackStrategy = fallbackStrategy;
                this.circularityLock = circularityLock;
                types = new ArrayList<Class<?>>();
            }

            protected void consider(Class<?> type, boolean modifiable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Does consider the retransformation or redefinition of a loaded type.
             *
             * @param matcher             A type matcher to apply.
             * @param listener            The listener to apply during the consideration.
             * @param typeDescription     The type description of the type being considered.
             * @param type                The loaded type being considered.
             * @param classBeingRedefined The loaded type being considered or {@code null} if it should be considered non-available.
             * @param module              The type's Java module or {@code null} if the current VM does not support modules.
             * @param modifiable          {@code true} if the considered type is considered modifiable.
             */
            private void doConsider(RawMatcher matcher, AgentBuilder.Listener listener, TypeDescription typeDescription, Class<?> type, @MaybeNull Class<?> classBeingRedefined, @MaybeNull JavaModule module, boolean modifiable) {
                if (!modifiable || !matcher.matches(typeDescription, type.getClassLoader(), module, classBeingRedefined, type.getProtectionDomain())) {
                    try {
                        try {
                            listener.onDiscovery(TypeDescription.ForLoadedType.getName(type), type.getClassLoader(), module, classBeingRedefined != null);
                            listener.onIgnored(typeDescription, type.getClassLoader(), module, classBeingRedefined != null);
                        } catch (Throwable throwable) {
                            listener.onError(TypeDescription.ForLoadedType.getName(type), type.getClassLoader(), module, classBeingRedefined != null, throwable);
                        } finally {
                            listener.onComplete(TypeDescription.ForLoadedType.getName(type), type.getClassLoader(), module, classBeingRedefined != null);
                        }
                    } catch (Throwable ignored) {
                        // Ignore exceptions that are thrown by listeners to mimic the behavior of a transformation.
                    }
                } else {
                    types.add(type);
                }
            }

            protected int apply(Instrumentation instrumentation, BatchAllocator redefinitionBatchAllocator, Listener redefinitionListener, int batch) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Applies this collector.
             *
             * @param instrumentation The instrumentation instance to apply the transformation for.
             * @param types           The types of the current patch to transform.
             * @throws UnmodifiableClassException If a class is not modifiable.
             * @throws ClassNotFoundException     If a class could not be found.
             */
            protected abstract void doApply(Instrumentation instrumentation, List<Class<?>> types) throws UnmodifiableClassException, ClassNotFoundException;

            /**
             * An iterator that allows prepending of iterables to be applied previous to another iterator.
             */
            protected static class PrependableIterator implements Iterator<List<Class<?>>> {

                /**
                 * The current iterator.
                 */
                private Iterator<? extends List<Class<?>>> current;

                /**
                 * The backlog of iterators to apply.
                 */
                private final List<Iterator<? extends List<Class<?>>>> backlog;

                /**
                 * Creates a new prependable iterator.
                 *
                 * @param origin The original iterable to begin with.
                 */
                protected PrependableIterator(Iterable<? extends List<Class<?>>> origin) {
                    current = origin.iterator();
                    backlog = new ArrayList<Iterator<? extends List<Class<?>>>>();
                }

                public void prepend(Iterable<? extends List<Class<?>>> iterable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean hasNext() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public List<Class<?>> next() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void remove() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A collector that applies a <b>redefinition</b> of already loaded classes.
             */
            protected static class ForRedefinition extends Collector {

                /**
                 * Creates a new collector for redefinition.
                 *
                 * @param matcher             The matcher to identify what types to redefine.
                 * @param poolStrategy        The pool strategy to use.
                 * @param locationStrategy    The location strategy to use.
                 * @param descriptionStrategy The description strategy for resolving type descriptions for types.
                 * @param listener            The listener to notify on transformations.
                 * @param fallbackStrategy    The fallback strategy to apply.
                 * @param circularityLock     The circularity lock to use.
                 */
                protected ForRedefinition(RawMatcher matcher, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, AgentBuilder.Listener listener, FallbackStrategy fallbackStrategy, CircularityLock circularityLock) {
                    super(matcher, poolStrategy, locationStrategy, descriptionStrategy, listener, fallbackStrategy, circularityLock);
                }

                @Override
                protected void doApply(Instrumentation instrumentation, List<Class<?>> types) throws UnmodifiableClassException, ClassNotFoundException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A collector that applies a <b>retransformation</b> of already loaded classes.
             */
            protected static class ForRetransformation extends Collector {

                /**
                 * Creates a collector to apply a retransformation.
                 *
                 * @param matcher             The matcher to identify what types to redefine.
                 * @param poolStrategy        The pool strategy to use.
                 * @param locationStrategy    The location strategy to use.
                 * @param descriptionStrategy The description strategy for resolving type descriptions for types.
                 * @param listener            The listener to notify on transformations.
                 * @param fallbackStrategy    The fallback strategy to apply.
                 * @param circularityLock     The circularity lock to use.
                 */
                protected ForRetransformation(RawMatcher matcher, PoolStrategy poolStrategy, LocationStrategy locationStrategy, DescriptionStrategy descriptionStrategy, AgentBuilder.Listener listener, FallbackStrategy fallbackStrategy, CircularityLock circularityLock) {
                    super(matcher, poolStrategy, locationStrategy, descriptionStrategy, listener, fallbackStrategy, circularityLock);
                }

                @Override
                protected void doApply(Instrumentation instrumentation, List<Class<?>> types) throws UnmodifiableClassException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * <p>
     * Implements the instrumentation of the {@code LambdaMetafactory} if this feature is enabled.
     * </p>
     * <p>
     * <b>Warning</b>: This feature is not recommended for production systems but only for experiments or debugging
     * purposes. It might no longer work in a future release and makes assumptions over JVM-internal API.
     * </p>
     */
    enum LambdaInstrumentationStrategy {

        /**
         * A strategy that enables instrumentation of the {@code LambdaMetafactory} if such a factory exists on the current VM.
         * Classes representing lambda expressions that are created by Byte Buddy are fully compatible to those created by
         * the JVM and can be serialized or deserialized to one another. The classes do however show a few differences:
         * <ul>
         * <li>Byte Buddy's classes are public with a public executing transformer. Doing so, it is not necessary to instantiate a
         * non-capturing lambda expression by reflection. This is done because Byte Buddy is not necessarily capable
         * of using reflection due to an active security manager.</li>
         * <li>Byte Buddy's classes are not marked as synthetic as an agent builder does not instrument synthetic classes
         * by default.</li>
         * </ul>
         */
        ENABLED {

            @Override
            protected void apply(ByteBuddy byteBuddy, Instrumentation instrumentation, ClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected boolean isInstrumented(@MaybeNull Class<?> type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A strategy that does not instrument the {@code LambdaMetafactory}.
         */
        DISABLED {

            @Override
            protected void apply(ByteBuddy byteBuddy, Instrumentation instrumentation, ClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected boolean isInstrumented(@MaybeNull Class<?> type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        public static void release(ClassFileTransformer classFileTransformer, Instrumentation instrumentation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static LambdaInstrumentationStrategy of(boolean enabled) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Applies a transformation to lambda instances if applicable.
         *
         * @param byteBuddy            The Byte Buddy instance to use.
         * @param instrumentation      The instrumentation instance for applying a redefinition.
         * @param classFileTransformer The class file transformer to apply.
         */
        protected abstract void apply(ByteBuddy byteBuddy, Instrumentation instrumentation, ClassFileTransformer classFileTransformer);

        public boolean isEnabled() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Validates if the supplied class is instrumented. For lambda types (which are loaded by anonymous class loader), this method
         * should return false if lambda instrumentation is disabled.
         *
         * @param type The redefined type or {@code null} if no such type exists.
         * @return {@code true} if the supplied type should be instrumented according to this strategy.
         */
        protected abstract boolean isInstrumented(@MaybeNull Class<?> type);

        /**
         * A factory for rewriting the JDK's {@code java.lang.invoke.LambdaMetafactory} methods for use with Byte Buddy. The code that is
         * created by this factory is roughly equivalent to the following:
         * <blockquote><pre>
         * public static CallSite metafactory(MethodHandles.Lookup caller,
         *                                    String interfaceMethodName,
         *                                    MethodType factoryType,
         *                                    MethodType interfaceMethodType,
         *                                    MethodHandle implementation,
         *                                    MethodType dynamicMethodType) throws Exception {
         *   boolean serializable = false;
         *  {@code List<Class<?>>} markerInterfaces = Collections.emptyList();
         *  {@code List<MethodType>} additionalBridges = Collections.emptyList();
         *   byte[] binaryRepresentation = (byte[]) ClassLoader.getSystemClassLoader().loadClass("net.bytebuddy.agent.builder.LambdaFactory").getDeclaredMethod("make",
         *     Object.class,
         *     String.class,
         *     Object.class,
         *     Object.class,
         *     Object.class,
         *     Object.class,
         *     boolean.class,
         *     List.class,
         *     List.class).invoke(null,
         *       caller,
         *       interfaceMethodName,
         *       factoryType,
         *       interfaceMethodType,
         *       implementation,
         *       dynamicMethodType,
         *       serializable,
         *       markerInterfaces,
         *       additionalBridges);
         *  {@code Class<?>} lambdaClass = ... // loading code
         *   return factoryType.parameterCount() == 0
         *     ? new ConstantCallSite(MethodHandles.constant(factoryType.returnType(), lambdaClass.getDeclaredConstructors()[0].newInstance()))
         *     : new ConstantCallSite(Lookup.IMPL_LOOKUP.findStatic(lambdaClass, "get$Lambda", factoryType));
         * }
         * </pre></blockquote>
         * The code's preamble is adjusted for the alternative metafactory to ressemble the following:
         * <blockquote><pre>
         * public static CallSite altMetafactory(MethodHandles.Lookup caller,
         *                                       String interfaceMethodName,
         *                                       MethodType factoryType,
         *                                       Object... argument) throws Exception {
         *   int flags = (Integer) argument[3];
         *   int index = 4;
         *  {@code Class<?>[]} markerInterface;
         *   if ((flags{@code &} 2) != 0) {
         *     int count = (Integer) argument[index++];
         *     markerInterface = new{@code Class<?>}[count];
         *     System.arraycopy(argument, index, markerInterface, 0, count);
         *     index += count;
         *   } else {
         *     markerInterface = new{@code Class<?>}[0];
         *   }
         *   MethodType[] additionalBridge;
         *   if ((flags{@code &} 2) != 0) {
         *     int count = (Integer) argument[index++];
         *     additionalBridge = new MethodType[count];
         *     System.arraycopy(argument, index, additionalBridge, 0, count);
         *   } else {
         *     additionalBridge = new MethodType[0];
         *   }
         *   MethodType interfaceMethodType = (MethodType) argument[0];
         *   MethodHandle implementation = (MethodHandle) argument[1];
         *   MethodType dynamicMethodType = (MethodType) argument[2];
         *   boolean serializable = (flags{@code &} 1) != 0;
         *  {@code List<Class<?>>} markerInterfaces = Arrays.asList(markerInterface);
         *  {@code List<MethodType>} additionalBridges = Arrays.asList(additionalBridge);
         *   // ... reminder of method as before
         * }
         * </pre></blockquote>
         */
        protected enum LambdaMetafactoryFactory implements ByteCodeAppender {

            /**
             * Implements the {@code java.lang.invoke.LambdaMetafactory#metafactory} method.
             */
            REGULAR(6, 11) {

                @Override
                protected void onDispatch(MethodVisitor methodVisitor) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * Implements the {@code java.lang.invoke.LambdaMetafactory#altMetafactory} method.
             */
            ALTERNATIVE(6, 16) {

                @Override
                protected void onDispatch(MethodVisitor methodVisitor) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ;

            /**
             * A loader for the generated lambda class.
             */
            private static final Loader LOADER = resolve();

            /**
             * Resolves the loader for the current VM.
             *
             * @return An appropriate loader.
             */
            @SuppressFBWarnings(value = { "DE_MIGHT_IGNORE", "REC_CATCH_EXCEPTION" }, justification = "Exception should not be rethrown but trigger a fallback.")
            private static Loader resolve() {
                try {
                    Class<?> type = Class.forName("java.lang.invoke.MethodHandles$Lookup", false, null);
                    type.getMethod("defineHiddenClass", byte[].class, boolean.class, Class.forName("[Ljava.lang.invoke.MethodHandles$Lookup$ClassOption;", false, null));
                    type.getMethod("defineHiddenClassWithClassData", byte[].class, Object.class, boolean.class, Class.forName("[Ljava.lang.invoke.MethodHandles$Lookup$ClassOption;", false, null));
                    return Loader.UsingMethodHandleLookup.INSTANCE;
                } catch (Exception ignored) {
                    /* do nothing */
                }
                for (Loader.UsingUnsafe loader : Loader.UsingUnsafe.values()) {
                    try {
                        Class.forName(loader.getType().replace('/', '.'), false, null).getMethod("defineAnonymousClass", Class.class, byte[].class, Object[].class);
                        return loader;
                    } catch (Exception ignored) {
                        /* do nothing */
                    }
                }
                return Loader.Unavailable.INSTANCE;
            }

            /**
             * The required stack size for this factory.
             */
            private final int stackSize;

            /**
             * The required local variable length for this factory.
             */
            private final int localVariableLength;

            /**
             * Creates a new factory.
             *
             * @param stackSize           The required stack size for this factory.
             * @param localVariableLength The required local variable length for this factory.
             */
            LambdaMetafactoryFactory(int stackSize, int localVariableLength) {
                this.stackSize = stackSize;
                this.localVariableLength = localVariableLength;
            }

            public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Invoked upon dispatch. As a result, all values that are presented to Byte Buddy's code generator
             * must be arranged on the stack.
             *
             * @param methodVisitor The method visitor to use.
             */
            protected abstract void onDispatch(MethodVisitor methodVisitor);

            /**
             * A loader is responsible for loading a generated class file in the current VM.
             */
            protected interface Loader {

                /**
                 * Applies this loader.
                 *
                 * @param methodVisitor The method visitor to use.
                 */
                void apply(MethodVisitor methodVisitor);

                /**
                 * Returns the stack size that is required to implement this loader.
                 *
                 * @return The stack size that is required to implement this loader.
                 */
                int getStackSize();

                /**
                 * Returns the local variable length that is required to implement this loader.
                 *
                 * @return The local variable length that is required to implement this loader.
                 */
                int getLocalVariableLength();

                /**
                 * An implementation that indicates that no loader is available.
                 */
                enum Unavailable implements Loader {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public void apply(MethodVisitor methodVisitor) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int getStackSize() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int getLocalVariableLength() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A loader that uses a method handle lookup object to load a class. This is implemented as follows:
                 * <blockquote><pre>
                 * MethodHandleInfo info = caller.revealDirect(implementation);
                 * boolean classData = (Modifier.isProtected(info.getModifiers())
                 *  {@code &&} !VerifyAccess.isSamePackage(caller.lookupClass(), info.getDeclaringClass()))
                 *   || info.getReferenceKind() == Opcodes.H_INVOKESPECIAL;
                 * MethodHandles.Lookup lookup;
                 * if (classData) {
                 *   lookup = caller.defineHiddenClassWithClassData(binaryRepresentation,
                 *     info,
                 *     true,
                 *     MethodHandles.Lookup.ClassOption.NESTMATE,
                 *     MethodHandles.Lookup.ClassOption.STRONG);
                 * } else {
                 *   lookup = caller.defineHiddenClass(binaryRepresentation,
                 *     true,
                 *     MethodHandles.Lookup.ClassOption.NESTMATE,
                 *     MethodHandles.Lookup.ClassOption.STRONG);
                 * }
                 * {@code Class<?>} lambdaClass = lookup.lookupClass();
                 * </pre></blockquote>
                 */
                enum UsingMethodHandleLookup implements Loader {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public void apply(MethodVisitor methodVisitor) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int getStackSize() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int getLocalVariableLength() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A loader that is using unsafe API to load a lambda implementation. The code for loading
                 * the class looks similar to the following:
                 * <blockquote><pre>
                 * Unsafe unsafe = Unsafe.getUnsafe();
                 * {@code Class<?>} lambdaClass = unsafe.defineAnonymousClass(caller.lookupClass(),
                 *   binaryRepresentation,
                 *   null);
                 * unsafe.ensureClassInitialized(lambdaClass);
                 * </pre></blockquote>
                 */
                enum UsingUnsafe implements Loader {

                    /**
                     * A loader that uses {@code jdk.internal.misc.Unsafe}.
                     */
                    JDK_INTERNAL_MISC_UNSAFE("jdk/internal/misc/Unsafe"),
                    /**
                     * A loader that uses {@code sun.misc.Unsafe}.
                     */
                    SUN_MISC_UNSAFE("sun/misc/Unsafe");

                    /**
                     * The internal name of the unsafe type.
                     */
                    private final String type;

                    /**
                     * Creates a new loader using unsafe API.
                     *
                     * @param type The internal name of the unsafe type.
                     */
                    UsingUnsafe(String type) {
                        this.type = type;
                    }

                    protected String getType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void apply(MethodVisitor methodVisitor) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int getStackSize() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int getLocalVariableLength() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }

        /**
         * A factory that creates instances that represent lambda expressions.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected static class LambdaInstanceFactory {

            /**
             * The name of a factory for a lambda expression.
             */
            private static final String LAMBDA_FACTORY = "get$Lambda";

            /**
             * A prefix for a field that represents a property of a lambda expression.
             */
            private static final String FIELD_PREFIX = "arg$";

            /**
             * The infix to use for naming classes that represent lambda expression. The additional prefix
             * is necessary because the subsequent counter is not sufficient to keep names unique compared
             * to the original factory.
             */
            private static final String LAMBDA_TYPE_INFIX = "$$Lambda$ByteBuddy$";

            /**
             * A type-safe constant to express that a class is not already loaded when applying a class file transformer.
             */
            @AlwaysNull
            private static final Class<?> NOT_PREVIOUSLY_DEFINED = null;

            /**
             * A counter for naming lambda expressions randomly.
             */
            private static final AtomicInteger LAMBDA_NAME_COUNTER = new AtomicInteger();

            /**
             * The Byte Buddy instance to use for creating lambda objects.
             */
            private final ByteBuddy byteBuddy;

            /**
             * Creates a new lambda instance factory.
             *
             * @param byteBuddy The Byte Buddy instance to use for creating lambda objects.
             */
            protected LambdaInstanceFactory(ByteBuddy byteBuddy) {
                this.byteBuddy = byteBuddy;
            }

            public byte[] make(Object targetTypeLookup, String lambdaMethodName, Object factoryMethodType, Object lambdaMethodType, Object targetMethodHandle, Object specializedLambdaMethodType, boolean serializable, List<Class<?>> markerInterfaces, List<?> additionalBridges, Collection<? extends ClassFileTransformer> classFileTransformers) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Implements a lambda class's executing transformer.
             */
            protected enum ConstructorImplementation implements Implementation {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                /**
                 * A reference to the {@link Object} class's default executing transformer.
                 */
                private final transient MethodDescription.InDefinedShape objectConstructor;

                /**
                 * Creates a new executing transformer implementation.
                 */
                ConstructorImplementation() {
                    objectConstructor = TypeDescription.ForLoadedType.of(Object.class).getDeclaredMethods().filter(isConstructor()).getOnly();
                }

                public ByteCodeAppender appender(Target implementationTarget) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public InstrumentedType prepare(InstrumentedType instrumentedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An appender to implement the executing transformer.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class Appender implements ByteCodeAppender {

                    /**
                     * The fields that are declared by the instrumented type.
                     */
                    private final List<FieldDescription.InDefinedShape> declaredFields;

                    /**
                     * Creates a new appender.
                     *
                     * @param declaredFields The fields that are declared by the instrumented type.
                     */
                    protected Appender(List<FieldDescription.InDefinedShape> declaredFields) {
                        this.declaredFields = declaredFields;
                    }

                    public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * An implementation of a instance factory for a lambda expression's class.
             */
            protected enum FactoryImplementation implements Implementation {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public ByteCodeAppender appender(Target implementationTarget) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public InstrumentedType prepare(InstrumentedType instrumentedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An appender for a lambda expression factory.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class Appender implements ByteCodeAppender {

                    /**
                     * The instrumented type.
                     */
                    private final TypeDescription instrumentedType;

                    /**
                     * Creates a new appender.
                     *
                     * @param instrumentedType The instrumented type.
                     */
                    protected Appender(TypeDescription instrumentedType) {
                        this.instrumentedType = instrumentedType;
                    }

                    public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * Implements a lambda expression's functional method.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class LambdaMethodImplementation implements Implementation {

                /**
                 * The type that defines the lambda expression.
                 */
                private final TypeDescription targetType;

                /**
                 * The handle of the target method of the lambda expression.
                 */
                private final JavaConstant.MethodHandle targetMethod;

                /**
                 * The specialized type of the lambda method.
                 */
                private final JavaConstant.MethodType specializedLambdaMethod;

                /**
                 * Creates a implementation of a lambda expression's functional method.
                 *
                 * @param targetType              The type that defines the lambda expression.
                 * @param targetMethod            The target method of the lambda expression.
                 * @param specializedLambdaMethod The specialized type of the lambda method.
                 */
                protected LambdaMethodImplementation(TypeDescription targetType, JavaConstant.MethodHandle targetMethod, JavaConstant.MethodType specializedLambdaMethod) {
                    this.targetType = targetType;
                    this.targetMethod = targetMethod;
                    this.specializedLambdaMethod = specializedLambdaMethod;
                }

                public ByteCodeAppender appender(Target implementationTarget) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public InstrumentedType prepare(InstrumentedType instrumentedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An appender for a lambda expression's functional method.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class Appender implements ByteCodeAppender {

                    /**
                     * A dispatcher using method handle lookup data, if available.
                     */
                    private static final Dispatcher LOOKUP_DATA_DISPATCHER = dispatcher();

                    /**
                     * Resolves the dispatcher to use for special method invocations.
                     *
                     * @return An appropriate dispatcher for the current VM.
                     */
                    @SuppressFBWarnings(value = "REC_CATCH_EXCEPTION", justification = "Exception should not be rethrown but trigger a fallback.")
                    private static Dispatcher dispatcher() {
                        try {
                            Class<?> type = Class.forName("java.lang.invoke.MethodHandles$Lookup", false, null);
                            type.getMethod("classData", type, String.class, Class.class);
                            return new Dispatcher.UsingMethodHandle(new MethodDescription.ForLoadedMethod(Class.forName("java.lang.invoke.MethodHandle", false, null).getMethod("invokeExact", Object[].class)));
                        } catch (Exception ignored) {
                            return Dispatcher.UsingDirectInvocation.INSTANCE;
                        }
                    }

                    /**
                     * The target method of the lambda expression.
                     */
                    private final MethodDescription targetMethod;

                    /**
                     * The specialized type of the lambda method.
                     */
                    private final JavaConstant.MethodType specializedLambdaMethod;

                    /**
                     * The instrumented type's declared fields.
                     */
                    private final List<FieldDescription.InDefinedShape> declaredFields;

                    /**
                     * The dispatcher to use.
                     */
                    private final Dispatcher dispatcher;

                    /**
                     * Creates an appender of a lambda expression's functional method.
                     *
                     * @param targetMethod            The target method of the lambda expression.
                     * @param specializedLambdaMethod The specialized type of the lambda method.
                     * @param declaredFields          The instrumented type's declared fields.
                     * @param dispatcher              The dispatcher to use.
                     */
                    protected Appender(MethodDescription targetMethod, JavaConstant.MethodType specializedLambdaMethod, List<FieldDescription.InDefinedShape> declaredFields, Dispatcher dispatcher) {
                        this.targetMethod = targetMethod;
                        this.specializedLambdaMethod = specializedLambdaMethod;
                        this.declaredFields = declaredFields;
                        this.dispatcher = dispatcher;
                    }

                    protected static ByteCodeAppender of(MethodDescription targetMethod, JavaConstant.MethodType specializedLambdaMethod, List<FieldDescription.InDefinedShape> declaredFields, JavaConstant.MethodHandle.HandleType handleType, TypeDescription targetType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A dispatcher for a lambda expression's implementation.
                     */
                    protected interface Dispatcher {

                        /**
                         * Initializes this invocation.
                         *
                         * @return A stack manipulation that represents the initialization.
                         */
                        StackManipulation initialize();

                        /**
                         * Invokes this invocation.
                         *
                         * @param methodDescription A description of the invoked method.
                         * @return A stack manipulation that represents the invocation.
                         */
                        StackManipulation invoke(MethodDescription methodDescription);

                        /**
                         * An invocation that is using a direct call to the target method.
                         */
                        enum UsingDirectInvocation implements Dispatcher {

                            /**
                             * The singleton instance.
                             */
                            INSTANCE;

                            public StackManipulation initialize() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public StackManipulation invoke(MethodDescription methodDescription) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }
                        }

                        /**
                         * An invocation that is using an exact invocation of a method handle.
                         */
                        @HashCodeAndEqualsPlugin.Enhance
                        class UsingMethodHandle extends StackManipulation.AbstractBase implements Dispatcher {

                            /**
                             * A description of {@code java.lang.invoke.MethodHandle#invokeExact(Object...)}.
                             */
                            private final MethodDescription.InDefinedShape invokeExact;

                            /**
                             * Creates a new dispatcher that is using a method handle.
                             *
                             * @param invokeExact A description of {@code java.lang.invoke.MethodHandle#invokeExact(Object...)}.
                             */
                            protected UsingMethodHandle(MethodDescription.InDefinedShape invokeExact) {
                                this.invokeExact = invokeExact;
                            }

                            public StackManipulation initialize() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public StackManipulation invoke(MethodDescription methodDescription) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }
                        }
                    }
                }
            }

            /**
             * Implements the {@code writeReplace} method for serializable lambda expressions.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class SerializationImplementation implements Implementation {

                /**
                 * The lambda expression's declaring type.
                 */
                private final TypeDescription targetType;

                /**
                 * The lambda expression's functional type.
                 */
                private final TypeDescription lambdaType;

                /**
                 * The lambda expression's functional method name.
                 */
                private final String lambdaMethodName;

                /**
                 * The method type of the lambda expression's functional method.
                 */
                private final JavaConstant.MethodType lambdaMethod;

                /**
                 * A handle that references the lambda expressions invocation target.
                 */
                private final JavaConstant.MethodHandle targetMethod;

                /**
                 * The specialized method type of the lambda expression's functional method.
                 */
                private final JavaConstant.MethodType specializedMethod;

                /**
                 * Creates a new implementation for a serializable's lambda expression's {@code writeReplace} method.
                 *
                 * @param targetType        The lambda expression's declaring type.
                 * @param lambdaType        The lambda expression's functional type.
                 * @param lambdaMethodName  The lambda expression's functional method name.
                 * @param lambdaMethod      The method type of the lambda expression's functional method.
                 * @param targetMethod      A handle that references the lambda expressions invocation target.
                 * @param specializedMethod The specialized method type of the lambda expression's functional method.
                 */
                protected SerializationImplementation(TypeDescription targetType, TypeDescription lambdaType, String lambdaMethodName, JavaConstant.MethodType lambdaMethod, JavaConstant.MethodHandle targetMethod, JavaConstant.MethodType specializedMethod) {
                    this.targetType = targetType;
                    this.lambdaType = lambdaType;
                    this.lambdaMethodName = lambdaMethodName;
                    this.lambdaMethod = lambdaMethod;
                    this.targetMethod = targetMethod;
                    this.specializedMethod = specializedMethod;
                }

                public ByteCodeAppender appender(Target implementationTarget) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public InstrumentedType prepare(InstrumentedType instrumentedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * Implements an explicit bridge method for a lambda expression.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class BridgeMethodImplementation implements Implementation {

                /**
                 * The name of the lambda expression's functional method.
                 */
                private final String lambdaMethodName;

                /**
                 * The actual type of the lambda expression's functional method.
                 */
                private final JavaConstant.MethodType lambdaMethod;

                /**
                 * Creates a new bridge method implementation for a lambda expression.
                 *
                 * @param lambdaMethodName The name of the lambda expression's functional method.
                 * @param lambdaMethod     The actual type of the lambda expression's functional method.
                 */
                protected BridgeMethodImplementation(String lambdaMethodName, JavaConstant.MethodType lambdaMethod) {
                    this.lambdaMethodName = lambdaMethodName;
                    this.lambdaMethod = lambdaMethod;
                }

                public ByteCodeAppender appender(Target implementationTarget) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public InstrumentedType prepare(InstrumentedType instrumentedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An appender for implementing a bridge method for a lambda expression.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class Appender implements ByteCodeAppender {

                    /**
                     * The invocation of the bridge's target method.
                     */
                    private final SpecialMethodInvocation bridgeTargetInvocation;

                    /**
                     * Creates a new appender for invoking a lambda expression's bridge method target.
                     *
                     * @param bridgeTargetInvocation The invocation of the bridge's target method.
                     */
                    protected Appender(SpecialMethodInvocation bridgeTargetInvocation) {
                        this.bridgeTargetInvocation = bridgeTargetInvocation;
                    }

                    public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }
    }

    /**
     * Determines how patching a {@link ResettableClassFileTransformer} resolves the transformer exchange.
     */
    enum PatchMode {

        /**
         * Allows for a short period where neither class file transformer is registered. This might allow
         * for classes to execute without instrumentation if they are loaded in a short moment where neither
         * transformer is registered. In some rare cases, this might also cause that these classes are not
         * instrumented as a result of the patching.
         */
        GAP {

            @Override
            protected Handler toHandler(ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * Allows for a short period where both class file transformer are registered. This might allow
         * for classes to apply both instrumentations. In some rare cases, this might also cause that both
         * instrumentations are permanently applied.
         */
        OVERLAP {

            @Override
            protected Handler toHandler(ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * Requires a {@link net.bytebuddy.agent.builder.ResettableClassFileTransformer.Substitutable} class file
         * transformer which can exchange the actual class file transformer without any overlaps or changes in order.
         * Normally, this can be achieved easily by adding {@link TransformerDecorator.ForSubstitution} as a last
         * decorator prior to installation.
         */
        SUBSTITUTE {

            @Override
            protected Handler toHandler(ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        protected static PatchMode of(ResettableClassFileTransformer classFileTransformer) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Resolves this strategy to a handler.
         *
         * @param classFileTransformer The class file transformer to deregister.
         * @return The handler to apply.
         */
        protected abstract Handler toHandler(ResettableClassFileTransformer classFileTransformer);

        /**
         * A handler to allow for callbacks prior and after registering a {@link ClassFileTransformer}.
         */
        protected interface Handler {

            /**
             * Invoked prior to registering a class file transformer.
             *
             * @param instrumentation The instrumentation to use.
             */
            void onBeforeRegistration(Instrumentation instrumentation);

            /**
             * Invoked upon registering a class file transformer.
             *
             * @param classFileTransformer The class file transformer to register.
             * @return {@code true} if a regular registration should be applied to the transformer.
             */
            boolean onRegistration(ResettableClassFileTransformer classFileTransformer);

            /**
             * Invoked right after registering a class file transformer.
             *
             * @param instrumentation The instrumentation to use.
             */
            void onAfterRegistration(Instrumentation instrumentation);

            /**
             * A non-operational handler.
             */
            enum NoOp implements Handler {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public void onBeforeRegistration(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean onRegistration(ResettableClassFileTransformer classFileTransformer) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onAfterRegistration(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A handler for patching by {@link PatchMode#GAP}.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForPatchWithGap implements Handler {

                /**
                 * The class file transformer to deregister.
                 */
                private final ResettableClassFileTransformer classFileTransformer;

                /**
                 * Creates a new handler.
                 *
                 * @param classFileTransformer The class file transformer to deregister.
                 */
                protected ForPatchWithGap(ResettableClassFileTransformer classFileTransformer) {
                    this.classFileTransformer = classFileTransformer;
                }

                public void onBeforeRegistration(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean onRegistration(ResettableClassFileTransformer classFileTransformer) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onAfterRegistration(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A handler for patching by {@link PatchMode#OVERLAP}.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForPatchWithOverlap implements Handler {

                /**
                 * The class file transformer to deregister.
                 */
                private final ResettableClassFileTransformer classFileTransformer;

                /**
                 * Creates a new handler.
                 *
                 * @param classFileTransformer The class file transformer to deregister.
                 */
                protected ForPatchWithOverlap(ResettableClassFileTransformer classFileTransformer) {
                    this.classFileTransformer = classFileTransformer;
                }

                public void onBeforeRegistration(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean onRegistration(ResettableClassFileTransformer classFileTransformer) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onAfterRegistration(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A handler for patching by {@link PatchMode#SUBSTITUTE}.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForPatchWithSubstitution implements Handler {

                /**
                 * The class file transformer to substitute.
                 */
                private final ResettableClassFileTransformer.Substitutable classFileTransformer;

                /**
                 * Creates a new handler for substitution.
                 *
                 * @param classFileTransformer The class file transformer to substitute.
                 */
                protected ForPatchWithSubstitution(ResettableClassFileTransformer.Substitutable classFileTransformer) {
                    this.classFileTransformer = classFileTransformer;
                }

                public void onBeforeRegistration(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean onRegistration(ResettableClassFileTransformer classFileTransformer) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onAfterRegistration(Instrumentation instrumentation) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * <p>
     * The default implementation of an {@link net.bytebuddy.agent.builder.AgentBuilder}.
     * </p>
     * <p>
     * By default, Byte Buddy ignores any types loaded by the bootstrap class loader and
     * any synthetic type. Self-injection and rebasing is enabled. In order to avoid class format changes, set
     * {@link AgentBuilder#disableClassFormatChanges()}. All types are parsed without their debugging information
     * ({@link PoolStrategy.Default#FAST}).
     * </p>
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Default implements AgentBuilder {

        /**
         * The name of the Byte Buddy {@code net.bytebuddy.agent.Installer} class.
         */
        private static final String INSTALLER_TYPE = "net.bytebuddy.agent.Installer";

        /**
         * The name of the getter for {@code net.bytebuddy.agent.Installer} to read the {@link Instrumentation}.
         */
        private static final String INSTALLER_GETTER = "getInstrumentation";

        /**
         * The value that is to be returned from a {@link java.lang.instrument.ClassFileTransformer} to indicate
         * that no class file transformation is to be applied.
         */
        @AlwaysNull
        private static final byte[] NO_TRANSFORMATION = null;

        /**
         * A type-safe constant to express that a class is not already loaded when applying a class file transformer.
         */
        @AlwaysNull
        private static final Class<?> NOT_PREVIOUSLY_DEFINED = null;

        /**
         * A dipatcher to use for interacting with the instrumentation API.
         */
        private static final Dispatcher DISPATCHER = doPrivileged(JavaDispatcher.of(Dispatcher.class));

        /**
         * The default circularity lock that assures that no agent created by any agent builder within this
         * class loader causes a class loading circularity.
         */
        private static final CircularityLock DEFAULT_LOCK = new CircularityLock.Default();

        /**
         * The {@link net.bytebuddy.ByteBuddy} instance to be used.
         */
        protected final ByteBuddy byteBuddy;

        /**
         * The listener to notify on transformations.
         */
        protected final Listener listener;

        /**
         * The circularity lock to use.
         */
        protected final CircularityLock circularityLock;

        /**
         * The pool strategy to use.
         */
        protected final PoolStrategy poolStrategy;

        /**
         * The definition handler to use.
         */
        protected final TypeStrategy typeStrategy;

        /**
         * The location strategy to use.
         */
        protected final LocationStrategy locationStrategy;

        /**
         * A class file locator to be used for additional lookup of globally available types.
         */
        protected final ClassFileLocator classFileLocator;

        /**
         * The native method strategy to use.
         */
        protected final NativeMethodStrategy nativeMethodStrategy;

        /**
         * The warmup strategy to use.
         */
        protected final WarmupStrategy warmupStrategy;

        /**
         * A decorator to wrap the created class file transformer.
         */
        protected final TransformerDecorator transformerDecorator;

        /**
         * The initialization strategy to use for creating classes.
         */
        protected final InitializationStrategy initializationStrategy;

        /**
         * The redefinition strategy to apply.
         */
        protected final RedefinitionStrategy redefinitionStrategy;

        /**
         * The discovery strategy for loaded types to be redefined.
         */
        protected final RedefinitionStrategy.DiscoveryStrategy redefinitionDiscoveryStrategy;

        /**
         * The batch allocator for the redefinition strategy to apply.
         */
        protected final RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator;

        /**
         * The redefinition listener for the redefinition strategy to apply.
         */
        protected final RedefinitionStrategy.Listener redefinitionListener;

        /**
         * The resubmission strategy to apply.
         */
        protected final RedefinitionStrategy.ResubmissionStrategy redefinitionResubmissionStrategy;

        /**
         * The injection strategy for injecting classes into a class loader.
         */
        protected final InjectionStrategy injectionStrategy;

        /**
         * A strategy to determine of the {@code LambdaMetafactory} should be instrumented to allow for the instrumentation
         * of classes that represent lambda expressions.
         */
        protected final LambdaInstrumentationStrategy lambdaInstrumentationStrategy;

        /**
         * The description strategy for resolving type descriptions for types.
         */
        protected final DescriptionStrategy descriptionStrategy;

        /**
         * The fallback strategy to apply.
         */
        protected final FallbackStrategy fallbackStrategy;

        /**
         * The class file buffer strategy to use.
         */
        protected final ClassFileBufferStrategy classFileBufferStrategy;

        /**
         * The installation listener to notify.
         */
        protected final InstallationListener installationListener;

        /**
         * Identifies types that should not be instrumented.
         */
        protected final RawMatcher ignoreMatcher;

        /**
         * The transformation object for handling type transformations.
         */
        protected final List<Transformation> transformations;

        /**
         * Creates a new default agent builder that uses a default {@link net.bytebuddy.ByteBuddy} instance for creating classes.
         */
        public Default() {
            this(new ByteBuddy());
        }

        /**
         * Creates a new agent builder with default settings. By default, Byte Buddy ignores any types loaded by the bootstrap class loader, any
         * type within a {@code net.bytebuddy} package and any synthetic type. Self-injection and rebasing is enabled. In order to avoid class format
         * changes, set {@link AgentBuilder#disableClassFormatChanges()}. All types are parsed without their debugging information
         * ({@link PoolStrategy.Default#FAST}).
         *
         * @param byteBuddy The Byte Buddy instance to be used.
         */
        public Default(ByteBuddy byteBuddy) {
            this(byteBuddy, Listener.NoOp.INSTANCE, DEFAULT_LOCK, PoolStrategy.Default.FAST, TypeStrategy.Default.REBASE, LocationStrategy.ForClassLoader.STRONG, ClassFileLocator.NoOp.INSTANCE, NativeMethodStrategy.Disabled.INSTANCE, WarmupStrategy.NoOp.INSTANCE, TransformerDecorator.NoOp.INSTANCE, new InitializationStrategy.SelfInjection.Split(), RedefinitionStrategy.DISABLED, RedefinitionStrategy.DiscoveryStrategy.SinglePass.INSTANCE, RedefinitionStrategy.BatchAllocator.ForTotal.INSTANCE, RedefinitionStrategy.Listener.NoOp.INSTANCE, RedefinitionStrategy.ResubmissionStrategy.Disabled.INSTANCE, InjectionStrategy.UsingReflection.INSTANCE, LambdaInstrumentationStrategy.DISABLED, DescriptionStrategy.Default.HYBRID, FallbackStrategy.ByThrowableType.ofOptionalTypes(), ClassFileBufferStrategy.Default.RETAINING, InstallationListener.NoOp.INSTANCE, new RawMatcher.Disjunction(new RawMatcher.ForElementMatchers(any(), isBootstrapClassLoader().or(isExtensionClassLoader())), new RawMatcher.ForElementMatchers(nameStartsWith("net.bytebuddy.").and(not(ElementMatchers.nameStartsWith(NamingStrategy.BYTE_BUDDY_RENAME_PACKAGE + "."))).or(nameStartsWith("sun.reflect.").or(nameStartsWith("jdk.internal.reflect."))).<TypeDescription>or(isSynthetic()))), Collections.<Transformation>emptyList());
        }

        /**
         * Creates a new default agent builder.
         *
         * @param byteBuddy                        The Byte Buddy instance to be used.
         * @param listener                         The listener to notify on transformations.
         * @param circularityLock                  The circularity lock to use.
         * @param poolStrategy                     The pool strategy to use.
         * @param typeStrategy                     The definition handler to use.
         * @param locationStrategy                 The location strategy to use.
         * @param classFileLocator                 A class file locator to be used for additional lookup of globally available types.
         * @param nativeMethodStrategy             The native method strategy to apply.
         * @param warmupStrategy                   The warmup strategy to use.
         * @param transformerDecorator             A decorator to wrap the created class file transformer.
         * @param initializationStrategy           The initialization strategy to use for transformed types.
         * @param redefinitionStrategy             The redefinition strategy to apply.
         * @param redefinitionDiscoveryStrategy    The discovery strategy for loaded types to be redefined.
         * @param redefinitionBatchAllocator       The batch allocator for the redefinition strategy to apply.
         * @param redefinitionListener             The redefinition listener for the redefinition strategy to apply.
         * @param redefinitionResubmissionStrategy The resubmission strategy to apply.
         * @param injectionStrategy                The injection strategy for injecting classes into a class loader.
         * @param lambdaInstrumentationStrategy    A strategy to determine of the {@code LambdaMetafactory} should be instrumented to allow for the
         *                                         instrumentation of classes that represent lambda expressions.
         * @param descriptionStrategy              The description strategy for resolving type descriptions for types.
         * @param fallbackStrategy                 The fallback strategy to apply.
         * @param classFileBufferStrategy          The class file buffer strategy to use.
         * @param installationListener             The installation listener to notify.
         * @param ignoreMatcher                    Identifies types that should not be instrumented.
         * @param transformations                  The transformations to apply for any non-ignored type.
         */
        protected Default(ByteBuddy byteBuddy, Listener listener, CircularityLock circularityLock, PoolStrategy poolStrategy, TypeStrategy typeStrategy, LocationStrategy locationStrategy, ClassFileLocator classFileLocator, NativeMethodStrategy nativeMethodStrategy, WarmupStrategy warmupStrategy, TransformerDecorator transformerDecorator, InitializationStrategy initializationStrategy, RedefinitionStrategy redefinitionStrategy, RedefinitionStrategy.DiscoveryStrategy redefinitionDiscoveryStrategy, RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator, RedefinitionStrategy.Listener redefinitionListener, RedefinitionStrategy.ResubmissionStrategy redefinitionResubmissionStrategy, InjectionStrategy injectionStrategy, LambdaInstrumentationStrategy lambdaInstrumentationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, ClassFileBufferStrategy classFileBufferStrategy, InstallationListener installationListener, RawMatcher ignoreMatcher, List<Transformation> transformations) {
            this.byteBuddy = byteBuddy;
            this.listener = listener;
            this.circularityLock = circularityLock;
            this.poolStrategy = poolStrategy;
            this.typeStrategy = typeStrategy;
            this.locationStrategy = locationStrategy;
            this.classFileLocator = classFileLocator;
            this.nativeMethodStrategy = nativeMethodStrategy;
            this.warmupStrategy = warmupStrategy;
            this.transformerDecorator = transformerDecorator;
            this.initializationStrategy = initializationStrategy;
            this.redefinitionStrategy = redefinitionStrategy;
            this.redefinitionDiscoveryStrategy = redefinitionDiscoveryStrategy;
            this.redefinitionBatchAllocator = redefinitionBatchAllocator;
            this.redefinitionListener = redefinitionListener;
            this.redefinitionResubmissionStrategy = redefinitionResubmissionStrategy;
            this.injectionStrategy = injectionStrategy;
            this.lambdaInstrumentationStrategy = lambdaInstrumentationStrategy;
            this.descriptionStrategy = descriptionStrategy;
            this.fallbackStrategy = fallbackStrategy;
            this.classFileBufferStrategy = classFileBufferStrategy;
            this.installationListener = installationListener;
            this.ignoreMatcher = ignoreMatcher;
            this.transformations = transformations;
        }

        /**
         * A proxy for {@code java.security.AccessController#doPrivileged} that is activated if available.
         *
         * @param action The action to execute from a privileged context.
         * @param <T>    The type of the action's resolved value.
         * @return The action's resolved value.
         */
        @AccessControllerPlugin.Enhance
        private static <T> T doPrivileged(PrivilegedAction<T> action) {
            return action.run();
        }

        public static AgentBuilder of(Plugin... plugin) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AgentBuilder of(List<? extends Plugin> plugins) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AgentBuilder of(EntryPoint entryPoint, Plugin... plugin) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AgentBuilder of(EntryPoint entryPoint, List<? extends Plugin> plugins) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AgentBuilder of(ClassFileVersion classFileVersion, Plugin... plugin) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AgentBuilder of(ClassFileVersion classFileVersion, List<? extends Plugin> plugins) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AgentBuilder of(EntryPoint entryPoint, ClassFileVersion classFileVersion, Plugin... plugin) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AgentBuilder of(EntryPoint entryPoint, ClassFileVersion classFileVersion, List<? extends Plugin> plugins) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(ByteBuddy byteBuddy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(Listener listener) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(CircularityLock circularityLock) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(TypeStrategy typeStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(PoolStrategy poolStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(LocationStrategy locationStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(ClassFileLocator classFileLocator) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder enableNativeMethodPrefix(String prefix) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder disableNativeMethodPrefix() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder warmUp(Class<?>... type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder warmUp(Collection<Class<?>> types) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(TransformerDecorator transformerDecorator) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public RedefinitionListenable.WithoutBatchStrategy with(RedefinitionStrategy redefinitionStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(InitializationStrategy initializationStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(LambdaInstrumentationStrategy lambdaInstrumentationStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(DescriptionStrategy descriptionStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(FallbackStrategy fallbackStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(ClassFileBufferStrategy classFileBufferStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(InstallationListener installationListener) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder with(InjectionStrategy injectionStrategy) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder disableClassFormatChanges() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, Class<?>... type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, JavaModule... module) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, Collection<? extends JavaModule> modules) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, Class<?>... type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, JavaModule... module) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, Collection<? extends JavaModule> modules) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Identified.Narrowable type(RawMatcher matcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Ignored ignore(ElementMatcher<? super TypeDescription> typeMatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Ignored ignore(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Ignored ignore(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Ignored ignore(RawMatcher rawMatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ResettableClassFileTransformer makeRaw() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Creates a new class file transformer with a given listener.
         *
         * @param listener             The listener to supply.
         * @param installationListener The installation listener to notify.
         * @param resubmissionEnforcer The resubmission enforcer to use.
         * @return The resettable class file transformer to use.
         */
        private ResettableClassFileTransformer makeRaw(Listener listener, InstallationListener installationListener, RedefinitionStrategy.ResubmissionEnforcer resubmissionEnforcer) {
            return ExecutingTransformer.FACTORY.make(byteBuddy, listener, poolStrategy, typeStrategy, locationStrategy, classFileLocator, nativeMethodStrategy, initializationStrategy, injectionStrategy, lambdaInstrumentationStrategy, descriptionStrategy, fallbackStrategy, classFileBufferStrategy, installationListener, ignoreMatcher, resubmissionEnforcer, transformations, circularityLock);
        }

        /**
         * Resolves the instrumentation provided by {@code net.bytebuddy.agent.Installer}.
         *
         * @return The installed instrumentation instance.
         */
        private static Instrumentation resolveByteBuddyAgentInstrumentation() {
            try {
                Class<?> installer = ClassLoader.getSystemClassLoader().loadClass(INSTALLER_TYPE);
                JavaModule source = JavaModule.ofType(AgentBuilder.class), target = JavaModule.ofType(installer);
                if (source != null && !source.canRead(target)) {
                    Class<?> module = Class.forName("java.lang.Module");
                    module.getMethod("addReads", module).invoke(source.unwrap(), target.unwrap());
                }
                return (Instrumentation) installer.getMethod(INSTALLER_GETTER).invoke(null);
            } catch (RuntimeException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new IllegalStateException("The Byte Buddy agent is not installed or not accessible", exception);
            }
        }

        public ResettableClassFileTransformer installOn(Instrumentation instrumentation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ResettableClassFileTransformer installOnByteBuddyAgent() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, RawMatcher differentialMatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, PatchMode patchMode) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, RawMatcher differentialMatcher, PatchMode patchMode) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ResettableClassFileTransformer patchOnByteBuddyAgent(ResettableClassFileTransformer classFileTransformer) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ResettableClassFileTransformer patchOnByteBuddyAgent(ResettableClassFileTransformer classFileTransformer, PatchMode patchMode) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Installs the class file transformer.
         *
         * @param instrumentation The instrumentation to install the matcher on.
         * @param matcher         The matcher to identify redefined types.
         * @param handler         The handler to use for implementing a patch mode.
         * @return The created class file transformer.
         */
        private ResettableClassFileTransformer doInstall(Instrumentation instrumentation, RawMatcher matcher, PatchMode.Handler handler) {
            if (!circularityLock.acquire()) {
                throw new IllegalStateException("Could not acquire the circularity lock upon installation.");
            }
            try {
                RedefinitionStrategy.ResubmissionStrategy.Installation installation = redefinitionResubmissionStrategy.apply(instrumentation, poolStrategy, locationStrategy, descriptionStrategy, fallbackStrategy, listener, installationListener, circularityLock, new Transformation.SimpleMatcher(ignoreMatcher, transformations), redefinitionStrategy, redefinitionBatchAllocator, redefinitionListener);
                ResettableClassFileTransformer classFileTransformer = transformerDecorator.decorate(makeRaw(installation.getListener(), installation.getInstallationListener(), installation.getResubmissionEnforcer()));
                installation.getInstallationListener().onBeforeInstall(instrumentation, classFileTransformer);
                try {
                    warmupStrategy.apply(classFileTransformer, locationStrategy, redefinitionStrategy, circularityLock, installation.getInstallationListener());
                    handler.onBeforeRegistration(instrumentation);
                    if (handler.onRegistration(classFileTransformer)) {
                        if (redefinitionStrategy.isRetransforming()) {
                            DISPATCHER.addTransformer(instrumentation, classFileTransformer, true);
                        } else {
                            instrumentation.addTransformer(classFileTransformer);
                        }
                    }
                    handler.onAfterRegistration(instrumentation);
                    nativeMethodStrategy.apply(instrumentation, classFileTransformer);
                    lambdaInstrumentationStrategy.apply(byteBuddy, instrumentation, classFileTransformer);
                    redefinitionStrategy.apply(instrumentation, poolStrategy, locationStrategy, descriptionStrategy, fallbackStrategy, redefinitionDiscoveryStrategy, lambdaInstrumentationStrategy, installation.getListener(), redefinitionListener, matcher, redefinitionBatchAllocator, circularityLock);
                } catch (@MaybeNull Throwable throwable) {
                    throwable = installation.getInstallationListener().onError(instrumentation, classFileTransformer, throwable);
                    if (throwable != null) {
                        instrumentation.removeTransformer(classFileTransformer);
                        throw new IllegalStateException("Could not install class file transformer", throwable);
                    }
                }
                installation.getInstallationListener().onInstall(instrumentation, classFileTransformer);
                return classFileTransformer;
            } finally {
                circularityLock.release();
            }
        }

        /**
         * A dispatcher for interacting with the instrumentation API.
         */
        @JavaDispatcher.Proxied("java.lang.instrument.Instrumentation")
        protected interface Dispatcher {

            /**
             * Returns {@code true} if the supplied instrumentation instance supports setting native method prefixes.
             *
             * @param instrumentation The instrumentation instance to use.
             * @return {@code true} if the supplied instrumentation instance supports native method prefixes.
             */
            @JavaDispatcher.Defaults
            boolean isNativeMethodPrefixSupported(Instrumentation instrumentation);

            /**
             * Sets a native method prefix for the supplied class file transformer.
             *
             * @param instrumentation      The instrumentation instance to use.
             * @param classFileTransformer The class file transformer for which the prefix is set.
             * @param prefix               The prefix to set.
             */
            void setNativeMethodPrefix(Instrumentation instrumentation, ClassFileTransformer classFileTransformer, String prefix);

            /**
             * Adds a class file transformer to an instrumentation instance.
             *
             * @param instrumentation      The instrumentation instance to use for registration.
             * @param classFileTransformer The class file transformer to register.
             * @param canRetransform       {@code true} if the class file transformer is capable of retransformation.
             */
            void addTransformer(Instrumentation instrumentation, ClassFileTransformer classFileTransformer, boolean canRetransform);
        }

        /**
         * A strategy for determining if a native method name prefix should be used when rebasing methods.
         */
        protected interface NativeMethodStrategy {

            /**
             * Resolves the method name transformer for this strategy.
             *
             * @return A method name transformer for this strategy.
             */
            MethodNameTransformer resolve();

            /**
             * Applies this native method strategy.
             *
             * @param instrumentation      The instrumentation to apply this strategy upon.
             * @param classFileTransformer The class file transformer being registered.
             */
            void apply(Instrumentation instrumentation, ClassFileTransformer classFileTransformer);

            /**
             * A native method strategy that suffixes method names with a random suffix and disables native method rebasement.
             */
            enum Disabled implements NativeMethodStrategy {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public MethodNameTransformer resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void apply(Instrumentation instrumentation, ClassFileTransformer classFileTransformer) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A native method strategy that prefixes method names with a fixed value for supporting rebasing of native methods.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForPrefix implements NativeMethodStrategy {

                /**
                 * The method name prefix.
                 */
                private final String prefix;

                /**
                 * Creates a new name prefixing native method strategy.
                 *
                 * @param prefix The method name prefix.
                 */
                protected ForPrefix(String prefix) {
                    this.prefix = prefix;
                }

                protected static NativeMethodStrategy of(String prefix) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public MethodNameTransformer resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void apply(Instrumentation instrumentation, ClassFileTransformer classFileTransformer) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A strategy to warm up a {@link ClassFileTransformer} before using it to eagerly load classes and to avoid
         * circularity errors when classes are loaded during actual transformation for the first time.
         */
        protected interface WarmupStrategy {

            /**
             * Applies this warm up strategy.
             *
             * @param classFileTransformer The class file transformer to warm up.
             * @param locationStrategy     The location strategy to use.
             * @param redefinitionStrategy The redefinition strategy being used.
             * @param circularityLock      The circularity lock to use.
             * @param listener             The listener to notify over warmup events.
             */
            void apply(ResettableClassFileTransformer classFileTransformer, LocationStrategy locationStrategy, RedefinitionStrategy redefinitionStrategy, CircularityLock circularityLock, InstallationListener listener);

            /**
             * Adds the provided types to this warmup strategy.
             *
             * @param types The types to add.
             * @return An appropriate warmup strategy.
             */
            WarmupStrategy with(Collection<Class<?>> types);

            /**
             * A non-operational warmup strategy.
             */
            enum NoOp implements WarmupStrategy {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public void apply(ResettableClassFileTransformer classFileTransformer, LocationStrategy locationStrategy, RedefinitionStrategy redefinitionStrategy, CircularityLock circularityLock, InstallationListener listener) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WarmupStrategy with(Collection<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An enabled warmup strategy.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Enabled implements WarmupStrategy {

                /**
                 * A dispatcher for invoking a {@link ClassFileTransformer} when the module system is available.
                 */
                private static final Dispatcher DISPATCHER = Default.doPrivileged(JavaDispatcher.of(Dispatcher.class));

                /**
                 * The types to warm up.
                 */
                private final Set<Class<?>> types;

                /**
                 * Creates a new enabled warmup strategy.
                 *
                 * @param types The types to warm up.
                 */
                protected Enabled(Set<Class<?>> types) {
                    this.types = types;
                }

                public void apply(ResettableClassFileTransformer classFileTransformer, LocationStrategy locationStrategy, RedefinitionStrategy redefinitionStrategy, CircularityLock circularityLock, InstallationListener listener) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WarmupStrategy with(Collection<Class<?>> types) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A dispatcher to interact with a {@link ClassFileTransformer} when the module system is active.
                 */
                @JavaDispatcher.Proxied("java.lang.instrument.ClassFileTransformer")
                protected interface Dispatcher {

                    /**
                     * Transforms a class.
                     *
                     * @param target               The transformer to use for transformation.
                     * @param module               The Java module of the transformed class.
                     * @param classLoader          The class loader of the transformed class or {@code null} if loaded by the boot loader.
                     * @param name                 The internal name of the transformed class.
                     * @param classBeingRedefined  The class being redefined or {@code null} if not a retransformation.
                     * @param protectionDomain     The class's protection domain or {@code null} if not available.
                     * @param binaryRepresentation The class's binary representation.
                     * @return The transformed class file or {@code null} if untransformed.
                     * @throws IllegalClassFormatException If the class file cannot be generated.
                     */
                    @MaybeNull
                    byte[] transform(ClassFileTransformer target, @MaybeNull @JavaDispatcher.Proxied("java.lang.Module") Object module, @MaybeNull ClassLoader classLoader, String name, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain, byte[] binaryRepresentation) throws IllegalClassFormatException;
                }
            }
        }

        /**
         * A transformation to apply.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected static class Transformation {

            /**
             * Indicates that a type should not be ignored.
             */
            @AlwaysNull
            private static final byte[] NONE = null;

            /**
             * The matcher to identify types for transformation.
             */
            private final RawMatcher matcher;

            /**
             * A list of transformers to apply.
             */
            private final List<Transformer> transformers;

            /**
             * {@code true} if this transformation is terminal.
             */
            private final boolean terminal;

            /**
             * Creates a new transformation.
             *
             * @param matcher      The matcher to identify types eligable for transformation.
             * @param transformers A list of transformers to apply.
             * @param terminal     Indicates that this transformation is terminal.
             */
            protected Transformation(RawMatcher matcher, List<Transformer> transformers, boolean terminal) {
                this.matcher = matcher;
                this.transformers = transformers;
                this.terminal = terminal;
            }

            protected RawMatcher getMatcher() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected List<Transformer> getTransformers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected boolean isTerminal() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A matcher that matches any type that is touched by a transformer without being ignored.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class SimpleMatcher implements RawMatcher {

                /**
                 * Identifies types that should not be instrumented.
                 */
                private final RawMatcher ignoreMatcher;

                /**
                 * The transformations to apply on non-ignored types.
                 */
                private final List<Transformation> transformations;

                /**
                 * Creates a new simple matcher.
                 *
                 * @param ignoreMatcher   Identifies types that should not be instrumented.
                 * @param transformations The transformations to apply on non-ignored types.
                 */
                protected SimpleMatcher(RawMatcher ignoreMatcher, List<Transformation> transformations) {
                    this.ignoreMatcher = ignoreMatcher;
                    this.transformations = transformations;
                }

                public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A matcher that considers the differential of two transformers' transformations.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class DifferentialMatcher implements RawMatcher {

                /**
                 * Identifies types that should not be instrumented.
                 */
                private final RawMatcher ignoreMatcher;

                /**
                 * The transformations to apply on non-ignored types.
                 */
                private final List<Transformation> transformations;

                /**
                 * The class file transformer representing the differential.
                 */
                private final ResettableClassFileTransformer classFileTransformer;

                /**
                 * Creates a new differential matcher.
                 *
                 * @param ignoreMatcher        Identifies types that should not be instrumented.
                 * @param transformations      The transformations to apply on non-ignored types.
                 * @param classFileTransformer The class file transformer representing the differential.
                 */
                protected DifferentialMatcher(RawMatcher ignoreMatcher, List<Transformation> transformations, ResettableClassFileTransformer classFileTransformer) {
                    this.ignoreMatcher = ignoreMatcher;
                    this.transformations = transformations;
                    this.classFileTransformer = classFileTransformer;
                }

                public boolean matches(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An iterator over a list of transformations that match a raw matcher specification.
             */
            protected static class TransformerIterator implements Iterator<Transformer> {

                /**
                 * A description of the matched type.
                 */
                private final TypeDescription typeDescription;

                /**
                 * The type's class loader.
                 */
                @MaybeNull
                private final ClassLoader classLoader;

                /**
                 * The type's module.
                 */
                @MaybeNull
                private final JavaModule module;

                /**
                 * The class being redefined or {@code null} if the type was not previously loaded.
                 */
                @MaybeNull
                private final Class<?> classBeingRedefined;

                /**
                 * The type's protection domain or {@code null} if not available.
                 */
                @MaybeNull
                private final ProtectionDomain protectionDomain;

                /**
                 * An iterator over the remaining transformations that were not yet considered.
                 */
                private final Iterator<Transformation> transformations;

                /**
                 * An iterator over the currently matched transformers.
                 */
                private Iterator<Transformer> transformers;

                /**
                 * Creates a new iterator.
                 *
                 * @param typeDescription     A description of the matched type.
                 * @param classLoader         The type's class loader.
                 * @param module              The type's module.
                 * @param classBeingRedefined The class being redefined or {@code null} if the type was not previously loaded.
                 * @param protectionDomain    The type's protection domain or {@code null} if not available.
                 * @param transformations     The matched transformations.
                 */
                protected TransformerIterator(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain, List<Transformation> transformations) {
                    this.typeDescription = typeDescription;
                    this.classLoader = classLoader;
                    this.module = module;
                    this.classBeingRedefined = classBeingRedefined;
                    this.protectionDomain = protectionDomain;
                    this.transformations = transformations.iterator();
                    transformers = Collections.<Transformer>emptySet().iterator();
                    while (!transformers.hasNext() && this.transformations.hasNext()) {
                        Transformation transformation = this.transformations.next();
                        if (transformation.getMatcher().matches(typeDescription, classLoader, module, classBeingRedefined, protectionDomain)) {
                            transformers = transformation.getTransformers().iterator();
                        }
                    }
                }

                public boolean hasNext() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Transformer next() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void remove() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A {@link java.lang.instrument.ClassFileTransformer} that implements the enclosing agent builder's
         * configuration.
         */
        protected static class ExecutingTransformer extends ResettableClassFileTransformer.AbstractBase {

            /**
             * A factory for creating a {@link ClassFileTransformer} that supports the features of the current VM.
             */
            protected static final Factory FACTORY = Default.doPrivileged(Factory.CreationAction.INSTANCE);

            /**
             * The Byte Buddy instance to be used.
             */
            private final ByteBuddy byteBuddy;

            /**
             * The pool strategy to use.
             */
            private final PoolStrategy poolStrategy;

            /**
             * The definition handler to use.
             */
            private final TypeStrategy typeStrategy;

            /**
             * The listener to notify on transformations.
             */
            private final Listener listener;

            /**
             * The native method strategy to apply.
             */
            private final NativeMethodStrategy nativeMethodStrategy;

            /**
             * The initialization strategy to use for transformed types.
             */
            private final InitializationStrategy initializationStrategy;

            /**
             * The injection strategy to use.
             */
            private final InjectionStrategy injectionStrategy;

            /**
             * The lambda instrumentation strategy to use.
             */
            private final LambdaInstrumentationStrategy lambdaInstrumentationStrategy;

            /**
             * The description strategy for resolving type descriptions for types.
             */
            private final DescriptionStrategy descriptionStrategy;

            /**
             * The location strategy to use.
             */
            private final LocationStrategy locationStrategy;

            /**
             * A class file locator for locating globally available types.
             */
            private final ClassFileLocator classFileLocator;

            /**
             * The fallback strategy to use.
             */
            private final FallbackStrategy fallbackStrategy;

            /**
             * The class file buffer strategy to use.
             */
            private final ClassFileBufferStrategy classFileBufferStrategy;

            /**
             * The installation listener to notify.
             */
            private final InstallationListener installationListener;

            /**
             * Identifies types that should not be instrumented.
             */
            private final RawMatcher ignoreMatcher;

            /**
             * The resubmission enforcer to use.
             */
            private final RedefinitionStrategy.ResubmissionEnforcer resubmissionEnforcer;

            /**
             * The transformations to apply on non-ignored types.
             */
            private final List<Transformation> transformations;

            /**
             * A lock that prevents circular class transformations.
             */
            private final CircularityLock circularityLock;

            /**
             * The access control context to use for loading classes or {@code null} if the
             * access controller is not available on the current VM.
             */
            @MaybeNull
            private final Object accessControlContext;

            /**
             * Creates a new class file transformer.
             *
             * @param byteBuddy                     The Byte Buddy instance to be used.
             * @param listener                      The listener to notify on transformations.
             * @param poolStrategy                  The pool strategy to use.
             * @param typeStrategy                  The definition handler to use.
             * @param locationStrategy              The location strategy to use.
             * @param classFileLocator              A class file locator for locating globally available types.
             * @param nativeMethodStrategy          The native method strategy to apply.
             * @param initializationStrategy        The initialization strategy to use for transformed types.
             * @param injectionStrategy             The injection strategy to use.
             * @param lambdaInstrumentationStrategy The lambda instrumentation strategy to use.
             * @param descriptionStrategy           The description strategy for resolving type descriptions for types.
             * @param fallbackStrategy              The fallback strategy to use.
             * @param installationListener          The installation listener to notify.
             * @param classFileBufferStrategy       The class file buffer strategy to use.
             * @param ignoreMatcher                 Identifies types that should not be instrumented.
             * @param resubmissionEnforcer          The resubmission enforcer to use.
             * @param transformations               The transformations to apply on non-ignored types.
             * @param circularityLock               The circularity lock to use.
             */
            public ExecutingTransformer(ByteBuddy byteBuddy, Listener listener, PoolStrategy poolStrategy, TypeStrategy typeStrategy, LocationStrategy locationStrategy, ClassFileLocator classFileLocator, NativeMethodStrategy nativeMethodStrategy, InitializationStrategy initializationStrategy, InjectionStrategy injectionStrategy, LambdaInstrumentationStrategy lambdaInstrumentationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, ClassFileBufferStrategy classFileBufferStrategy, InstallationListener installationListener, RawMatcher ignoreMatcher, RedefinitionStrategy.ResubmissionEnforcer resubmissionEnforcer, List<Transformation> transformations, CircularityLock circularityLock) {
                this.byteBuddy = byteBuddy;
                this.typeStrategy = typeStrategy;
                this.poolStrategy = poolStrategy;
                this.locationStrategy = locationStrategy;
                this.classFileLocator = classFileLocator;
                this.listener = listener;
                this.nativeMethodStrategy = nativeMethodStrategy;
                this.initializationStrategy = initializationStrategy;
                this.injectionStrategy = injectionStrategy;
                this.lambdaInstrumentationStrategy = lambdaInstrumentationStrategy;
                this.descriptionStrategy = descriptionStrategy;
                this.fallbackStrategy = fallbackStrategy;
                this.classFileBufferStrategy = classFileBufferStrategy;
                this.installationListener = installationListener;
                this.ignoreMatcher = ignoreMatcher;
                this.resubmissionEnforcer = resubmissionEnforcer;
                this.transformations = transformations;
                this.circularityLock = circularityLock;
                accessControlContext = getContext();
            }

            /**
             * A proxy for {@code java.security.AccessController#getContext} that is activated if available.
             *
             * @return The current access control context or {@code null} if the current VM does not support it.
             */
            @MaybeNull
            @AccessControllerPlugin.Enhance
            private static Object getContext() {
                return null;
            }

            /**
             * A proxy for {@code java.security.AccessController#doPrivileged} that is activated if available.
             *
             * @param action  The action to execute from a privileged context.
             * @param context The access control context or {@code null} if the current VM does not support it.
             * @param <T>     The type of the action's resolved value.
             * @return The action's resolved value.
             */
            @AccessControllerPlugin.Enhance
            private static <T> T doPrivileged(PrivilegedAction<T> action, @MaybeNull @SuppressWarnings("unused") Object context) {
                return action.run();
            }

            @MaybeNull
            public byte[] transform(@MaybeNull ClassLoader classLoader, @MaybeNull String internalName, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain, byte[] binaryRepresentation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            protected byte[] transform(Object rawModule, @MaybeNull ClassLoader classLoader, @MaybeNull String internalName, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain, byte[] binaryRepresentation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Applies a transformation for a class that was captured by this {@link ClassFileTransformer}.
             *
             * @param module               The instrumented class's Java module in its wrapped form or {@code null} if the current VM does not support modules.
             * @param classLoader          The instrumented class's class loader.
             * @param internalName         The internal name of the instrumented class.
             * @param classBeingRedefined  The loaded {@link Class} being redefined or {@code null} if no such class exists.
             * @param protectionDomain     The instrumented type's protection domain or {@code null} if not available.
             * @param binaryRepresentation The class file of the instrumented class in its current state.
             * @return The transformed class file or an empty byte array if this transformer does not apply an instrumentation.
             */
            @MaybeNull
            private byte[] transform(@MaybeNull JavaModule module, @MaybeNull ClassLoader classLoader, @MaybeNull String internalName, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain, byte[] binaryRepresentation) {
                if (internalName == null || !lambdaInstrumentationStrategy.isInstrumented(classBeingRedefined)) {
                    return NO_TRANSFORMATION;
                }
                String name = internalName.replace('/', '.');
                try {
                    if (resubmissionEnforcer.isEnforced(name, classLoader, module, classBeingRedefined)) {
                        return NO_TRANSFORMATION;
                    }
                } catch (Throwable throwable) {
                    try {
                        listener.onDiscovery(name, classLoader, module, classBeingRedefined != null);
                    } finally {
                        listener.onError(name, classLoader, module, classBeingRedefined != null, throwable);
                    }
                    throw new IllegalStateException("Failed transformation of " + name, throwable);
                }
                try {
                    listener.onDiscovery(name, classLoader, module, classBeingRedefined != null);
                    ClassFileLocator classFileLocator = new ClassFileLocator.Compound(classFileBufferStrategy.resolve(name, binaryRepresentation, classLoader, module, protectionDomain), this.classFileLocator, locationStrategy.classFileLocator(classLoader, module));
                    TypePool typePool = classFileBufferStrategy.typePool(poolStrategy, classFileLocator, classLoader, name);
                    try {
                        return doTransform(module, classLoader, name, classBeingRedefined, classBeingRedefined != null, protectionDomain, typePool, classFileLocator);
                    } catch (Throwable throwable) {
                        if (classBeingRedefined != null && descriptionStrategy.isLoadedFirst() && fallbackStrategy.isFallback(classBeingRedefined, throwable)) {
                            return doTransform(module, classLoader, name, NOT_PREVIOUSLY_DEFINED, Listener.LOADED, protectionDomain, typePool, classFileLocator);
                        } else {
                            throw throwable;
                        }
                    }
                } catch (Throwable throwable) {
                    listener.onError(name, classLoader, module, classBeingRedefined != null, throwable);
                    throw new IllegalStateException("Failed transformation of " + name, throwable);
                } finally {
                    listener.onComplete(name, classLoader, module, classBeingRedefined != null);
                }
            }

            /**
             * Applies a transformation for a class that was captured by this {@link ClassFileTransformer}.
             *
             * @param module              The instrumented class's Java module in its wrapped form or {@code null} if the current VM does not support modules.
             * @param classLoader         The instrumented class's class loader.
             * @param name                The binary name of the instrumented class.
             * @param classBeingRedefined The loaded {@link Class} being redefined or {@code null} if no such class exists.
             * @param loaded              {@code true} if the instrumented type is loaded.
             * @param protectionDomain    The instrumented type's protection domain or {@code null} if not available.
             * @param typePool            The type pool to use.
             * @param classFileLocator    The class file locator to use.
             * @return The transformed class file or an empty byte array if this transformer does not apply an instrumentation.
             */
            @MaybeNull
            private byte[] doTransform(@MaybeNull JavaModule module, @MaybeNull ClassLoader classLoader, String name, @MaybeNull Class<?> classBeingRedefined, boolean loaded, @MaybeNull ProtectionDomain protectionDomain, TypePool typePool, ClassFileLocator classFileLocator) {
                TypeDescription typeDescription = descriptionStrategy.apply(name, classBeingRedefined, typePool, circularityLock, classLoader, module);
                List<Transformer> transformers = new ArrayList<Transformer>();
                if (!ignoreMatcher.matches(typeDescription, classLoader, module, classBeingRedefined, protectionDomain)) {
                    for (Transformation transformation : transformations) {
                        if (transformation.getMatcher().matches(typeDescription, classLoader, module, classBeingRedefined, protectionDomain)) {
                            transformers.addAll(transformation.getTransformers());
                            if (transformation.isTerminal()) {
                                break;
                            }
                        }
                    }
                }
                if (transformers.isEmpty()) {
                    listener.onIgnored(typeDescription, classLoader, module, loaded);
                    return Transformation.NONE;
                }
                DynamicType.Builder<?> builder = typeStrategy.builder(typeDescription, byteBuddy, classFileLocator, nativeMethodStrategy.resolve(), classLoader, module, protectionDomain);
                InitializationStrategy.Dispatcher dispatcher = initializationStrategy.dispatcher();
                for (Transformer transformer : transformers) {
                    builder = transformer.transform(builder, typeDescription, classLoader, module, protectionDomain);
                }
                DynamicType.Unloaded<?> dynamicType = dispatcher.apply(builder).make(TypeResolutionStrategy.Disabled.INSTANCE, typePool);
                dispatcher.register(dynamicType, classLoader, protectionDomain, injectionStrategy);
                listener.onTransformation(typeDescription, classLoader, module, loaded, dynamicType);
                return dynamicType.getBytes();
            }

            public Iterator<Transformer> iterator(TypeDescription typeDescription, @MaybeNull ClassLoader classLoader, @MaybeNull JavaModule module, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public synchronized boolean reset(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, RedefinitionStrategy redefinitionStrategy, RedefinitionStrategy.DiscoveryStrategy redefinitionDiscoveryStrategy, RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator, RedefinitionStrategy.Listener redefinitionListener) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /* does not implement hashCode and equals in order to align with identity treatment of the JVM */
            /**
             * A factory for creating a {@link ClassFileTransformer} for the current VM.
             */
            protected interface Factory {

                /**
                 * Creates a new class file transformer for the current VM.
                 *
                 * @param byteBuddy                     The Byte Buddy instance to be used.
                 * @param listener                      The listener to notify on transformations.
                 * @param poolStrategy                  The pool strategy to use.
                 * @param typeStrategy                  The definition handler to use.
                 * @param locationStrategy              The location strategy to use.
                 * @param classFileLocator              A class file locator for locating globally available types.
                 * @param nativeMethodStrategy          The native method strategy to apply.
                 * @param initializationStrategy        The initialization strategy to use for transformed types.
                 * @param injectionStrategy             The injection strategy to use.
                 * @param lambdaInstrumentationStrategy The lambda instrumentation strategy to use.
                 * @param descriptionStrategy           The description strategy for resolving type descriptions for types.
                 * @param fallbackStrategy              The fallback strategy to use.
                 * @param classFileBufferStrategy       The class file buffer strategy to use.
                 * @param installationListener          The installation listener to notify.
                 * @param ignoreMatcher                 Identifies types that should not be instrumented.
                 * @param resubmissionEnforcer          The resubmission enforcer to use.
                 * @param transformations               The transformations to apply on non-ignored types.
                 * @param circularityLock               The circularity lock to use.
                 * @return A class file transformer for the current VM that supports the API of the current VM.
                 */
                ResettableClassFileTransformer make(ByteBuddy byteBuddy, Listener listener, PoolStrategy poolStrategy, TypeStrategy typeStrategy, LocationStrategy locationStrategy, ClassFileLocator classFileLocator, NativeMethodStrategy nativeMethodStrategy, InitializationStrategy initializationStrategy, InjectionStrategy injectionStrategy, LambdaInstrumentationStrategy lambdaInstrumentationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, ClassFileBufferStrategy classFileBufferStrategy, InstallationListener installationListener, RawMatcher ignoreMatcher, RedefinitionStrategy.ResubmissionEnforcer resubmissionEnforcer, List<Transformation> transformations, CircularityLock circularityLock);

                /**
                 * An action to create an implementation of {@link ExecutingTransformer} that support Java 9 modules.
                 */
                enum CreationAction implements PrivilegedAction<Factory> {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    @SuppressFBWarnings(value = "REC_CATCH_EXCEPTION", justification = "Exception should not be rethrown but trigger a fallback.")
                    public Factory run() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A factory for a class file transformer on a JVM that supports the {@code java.lang.Module} API to override
                 * the newly added method of the {@link ClassFileTransformer} to capture an instrumented class's module.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForJava9CapableVm implements Factory {

                    /**
                     * A constructor for creating a {@link ClassFileTransformer} that overrides the newly added method for extracting
                     * the {@code java.lang.Module} of an instrumented class.
                     */
                    private final Constructor<? extends ResettableClassFileTransformer> executingTransformer;

                    /**
                     * Creates a class file transformer factory for a Java 9 capable VM.
                     *
                     * @param executingTransformer A constructor for creating a {@link ClassFileTransformer} that overrides the newly added
                     *                             method for extracting the {@code java.lang.Module} of an instrumented class.
                     */
                    protected ForJava9CapableVm(Constructor<? extends ResettableClassFileTransformer> executingTransformer) {
                        this.executingTransformer = executingTransformer;
                    }

                    public ResettableClassFileTransformer make(ByteBuddy byteBuddy, Listener listener, PoolStrategy poolStrategy, TypeStrategy typeStrategy, LocationStrategy locationStrategy, ClassFileLocator classFileLocator, NativeMethodStrategy nativeMethodStrategy, InitializationStrategy initializationStrategy, InjectionStrategy injectionStrategy, LambdaInstrumentationStrategy lambdaInstrumentationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, ClassFileBufferStrategy classFileBufferStrategy, InstallationListener installationListener, RawMatcher ignoreMatcher, RedefinitionStrategy.ResubmissionEnforcer resubmissionEnforcer, List<Transformation> transformations, CircularityLock circularityLock) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A factory for a {@link ClassFileTransformer} on a VM that does not support the {@code java.lang.Module} API.
                 */
                enum ForLegacyVm implements Factory {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public ResettableClassFileTransformer make(ByteBuddy byteBuddy, Listener listener, PoolStrategy poolStrategy, TypeStrategy typeStrategy, LocationStrategy locationStrategy, ClassFileLocator classFileLocator, NativeMethodStrategy nativeMethodStrategy, InitializationStrategy initializationStrategy, InjectionStrategy injectionStrategy, LambdaInstrumentationStrategy lambdaInstrumentationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, ClassFileBufferStrategy classFileBufferStrategy, InstallationListener installationListener, RawMatcher ignoreMatcher, RedefinitionStrategy.ResubmissionEnforcer resubmissionEnforcer, List<Transformation> transformations, CircularityLock circularityLock) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A privileged action for transforming a class on a JVM prior to Java 9.
             */
            @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
            protected class LegacyVmDispatcher implements PrivilegedAction<byte[]> {

                /**
                 * The type's class loader or {@code null} if the bootstrap class loader is represented.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final ClassLoader classLoader;

                /**
                 * The type's internal name or {@code null} if no such name exists.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final String internalName;

                /**
                 * The class being redefined or {@code null} if no such class exists.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final Class<?> classBeingRedefined;

                /**
                 * The type's protection domain or {@code null} if not available.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final ProtectionDomain protectionDomain;

                /**
                 * The type's binary representation.
                 */
                private final byte[] binaryRepresentation;

                /**
                 * Creates a new type transformation dispatcher.
                 *
                 * @param classLoader          The type's class loader or {@code null} if the bootstrap class loader is represented.
                 * @param internalName         The type's internal name or {@code null} if no such name exists.
                 * @param classBeingRedefined  The class being redefined or {@code null} if no such class exists.
                 * @param protectionDomain     The type's protection domain or {@code null} if not available.
                 * @param binaryRepresentation The type's binary representation.
                 */
                protected LegacyVmDispatcher(@MaybeNull ClassLoader classLoader, @MaybeNull String internalName, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain, byte[] binaryRepresentation) {
                    this.classLoader = classLoader;
                    this.internalName = internalName;
                    this.classBeingRedefined = classBeingRedefined;
                    this.protectionDomain = protectionDomain;
                    this.binaryRepresentation = binaryRepresentation;
                }

                @MaybeNull
                public byte[] run() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A privileged action for transforming a class on a JVM that supports modules.
             */
            @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
            protected class Java9CapableVmDispatcher implements PrivilegedAction<byte[]> {

                /**
                 * The type's {@code java.lang.Module}.
                 */
                private final Object rawModule;

                /**
                 * The type's class loader or {@code null} if the type is loaded by the bootstrap loader.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final ClassLoader classLoader;

                /**
                 * The type's internal name or {@code null} if no such name exists.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final String internalName;

                /**
                 * The class being redefined or {@code null} if no such class exists.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final Class<?> classBeingRedefined;

                /**
                 * The type's protection domain or {@code null} if not available.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final ProtectionDomain protectionDomain;

                /**
                 * The type's binary representation.
                 */
                private final byte[] binaryRepresentation;

                /**
                 * Creates a new legacy dispatcher.
                 *
                 * @param rawModule            The type's {@code java.lang.Module}.
                 * @param classLoader          The type's class loader or {@code null} if the type is loaded by the bootstrap loader.
                 * @param internalName         The type's internal name or {@code null} if no such name exists.
                 * @param classBeingRedefined  The class being redefined or {@code null} if no such class exists.
                 * @param protectionDomain     The type's protection domain or {@code null} if not available.
                 * @param binaryRepresentation The type's binary representation.
                 */
                protected Java9CapableVmDispatcher(Object rawModule, @MaybeNull ClassLoader classLoader, @MaybeNull String internalName, @MaybeNull Class<?> classBeingRedefined, @MaybeNull ProtectionDomain protectionDomain, byte[] binaryRepresentation) {
                    this.rawModule = rawModule;
                    this.classLoader = classLoader;
                    this.internalName = internalName;
                    this.classBeingRedefined = classBeingRedefined;
                    this.protectionDomain = protectionDomain;
                    this.binaryRepresentation = binaryRepresentation;
                }

                @MaybeNull
                public byte[] run() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * An abstract implementation of an agent builder that delegates all invocation to another instance.
         */
        protected abstract static class Delegator implements AgentBuilder {

            /**
             * Materializes the currently described {@link net.bytebuddy.agent.builder.AgentBuilder}.
             *
             * @return An agent builder that represents the currently described entry of this instance.
             */
            protected abstract AgentBuilder materialize();

            public AgentBuilder with(ByteBuddy byteBuddy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(Listener listener) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(CircularityLock circularityLock) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(TypeStrategy typeStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(PoolStrategy poolStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(LocationStrategy locationStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(ClassFileLocator classFileLocator) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(InitializationStrategy initializationStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RedefinitionListenable.WithoutBatchStrategy with(RedefinitionStrategy redefinitionStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(LambdaInstrumentationStrategy lambdaInstrumentationStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(DescriptionStrategy descriptionStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(FallbackStrategy fallbackStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(ClassFileBufferStrategy classFileBufferStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(InstallationListener installationListener) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(InjectionStrategy injectionStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder with(TransformerDecorator transformerDecorator) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder enableNativeMethodPrefix(String prefix) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder disableNativeMethodPrefix() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder disableClassFormatChanges() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder warmUp(Class<?>... type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder warmUp(Collection<Class<?>> types) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, Class<?>... type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, JavaModule... module) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder assureReadEdgeTo(Instrumentation instrumentation, Collection<? extends JavaModule> modules) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, Class<?>... type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, JavaModule... module) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder assureReadEdgeFromAndTo(Instrumentation instrumentation, Collection<? extends JavaModule> modules) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Identified.Narrowable type(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Identified.Narrowable type(RawMatcher matcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Ignored ignore(ElementMatcher<? super TypeDescription> ignoredTypes) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Ignored ignore(ElementMatcher<? super TypeDescription> ignoredTypes, ElementMatcher<? super ClassLoader> ignoredClassLoaders) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Ignored ignore(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Ignored ignore(RawMatcher rawMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ClassFileTransformer makeRaw() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ResettableClassFileTransformer installOn(Instrumentation instrumentation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ResettableClassFileTransformer installOnByteBuddyAgent() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, RawMatcher differentialMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, PatchMode patchMode) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ResettableClassFileTransformer patchOn(Instrumentation instrumentation, ResettableClassFileTransformer classFileTransformer, RawMatcher differentialMatcher, PatchMode patchMode) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ResettableClassFileTransformer patchOnByteBuddyAgent(ResettableClassFileTransformer classFileTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ResettableClassFileTransformer patchOnByteBuddyAgent(ResettableClassFileTransformer classFileTransformer, PatchMode patchMode) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An abstract base implementation of a matchable.
             *
             * @param <S> The type that is produced by chaining a matcher.
             */
            protected abstract static class Matchable<S extends AgentBuilder.Matchable<S>> extends Delegator implements AgentBuilder.Matchable<S> {

                public S and(ElementMatcher<? super TypeDescription> typeMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public S and(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public S and(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public S or(ElementMatcher<? super TypeDescription> typeMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public S or(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public S or(ElementMatcher<? super TypeDescription> typeMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A delegator transformer for further precising what types to ignore.
         */
        @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
        protected class Ignoring extends Delegator.Matchable<Ignored> implements Ignored {

            /**
             * A matcher for identifying types that should not be instrumented.
             */
            private final RawMatcher rawMatcher;

            /**
             * Creates a new agent builder for further specifying what types to ignore.
             *
             * @param rawMatcher A matcher for identifying types that should not be instrumented.
             */
            protected Ignoring(RawMatcher rawMatcher) {
                this.rawMatcher = rawMatcher;
            }

            @Override
            protected AgentBuilder materialize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Ignored and(RawMatcher rawMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Ignored or(RawMatcher rawMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A helper class that describes a {@link net.bytebuddy.agent.builder.AgentBuilder.Default} after supplying
         * a {@link net.bytebuddy.agent.builder.AgentBuilder.RawMatcher} such that one or several
         * {@link net.bytebuddy.agent.builder.AgentBuilder.Transformer}s can be supplied.
         */
        @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
        protected class Transforming extends Delegator.Matchable<Identified.Narrowable> implements Identified.Extendable, Identified.Narrowable {

            /**
             * The supplied raw matcher.
             */
            private final RawMatcher rawMatcher;

            /**
             * The supplied transformer.
             */
            private final List<Transformer> transformers;

            /**
             * {@code true} if this transformer is a terminal transformation.
             */
            private final boolean terminal;

            /**
             * Creates a new matched default agent builder.
             *
             * @param rawMatcher   The supplied raw matcher.
             * @param transformers The transformers to apply.
             * @param terminal     {@code true} if this transformer is a terminal transformation.
             */
            protected Transforming(RawMatcher rawMatcher, List<Transformer> transformers, boolean terminal) {
                this.rawMatcher = rawMatcher;
                this.transformers = transformers;
                this.terminal = terminal;
            }

            @Override
            protected AgentBuilder materialize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Identified.Extendable transform(Transformer transformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AgentBuilder asTerminalTransformation() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Narrowable and(RawMatcher rawMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Narrowable or(RawMatcher rawMatcher) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An implementation of a default agent builder that allows for refinement of the redefinition strategy.
         */
        protected static class Redefining extends Default implements RedefinitionListenable.WithoutBatchStrategy {

            /**
             * Creates a new default agent builder that allows for refinement of the redefinition strategy.
             *
             * @param byteBuddy                        The Byte Buddy instance to be used.
             * @param listener                         The listener to notify on transformations.
             * @param circularityLock                  The circularity lock to use.
             * @param poolStrategy                     The pool strategy to use.
             * @param typeStrategy                     The definition handler to use.
             * @param locationStrategy                 The location strategy to use.
             * @param classFileLocator                 A class file locator to be used for additional lookup of globally available types.
             * @param nativeMethodStrategy             The native method strategy to apply.
             * @param warmupStrategy                   The warmup strategy to use.
             * @param transformerDecorator             A decorator to wrap the created class file transformer.
             * @param initializationStrategy           The initialization strategy to use for transformed types.
             * @param redefinitionStrategy             The redefinition strategy to apply.
             * @param redefinitionDiscoveryStrategy    The discovery strategy for loaded types to be redefined.
             * @param redefinitionBatchAllocator       The batch allocator for the redefinition strategy to apply.
             * @param redefinitionListener             The redefinition listener for the redefinition strategy to apply.
             * @param redefinitionResubmissionStrategy The resubmission strategy to apply.
             * @param injectionStrategy                The injection strategy to use.
             * @param lambdaInstrumentationStrategy    A strategy to determine of the {@code LambdaMetafactory} should be instrumented to allow for the
             *                                         instrumentation of classes that represent lambda expressions.
             * @param descriptionStrategy              The description strategy for resolving type descriptions for types.
             * @param fallbackStrategy                 The fallback strategy to apply.
             * @param classFileBufferStrategy          The class file buffer strategy to use.
             * @param installationListener             The installation listener to notify.
             * @param ignoreMatcher                    Identifies types that should not be instrumented.
             * @param transformations                  The transformations to apply on non-ignored types.
             */
            protected Redefining(ByteBuddy byteBuddy, Listener listener, CircularityLock circularityLock, PoolStrategy poolStrategy, TypeStrategy typeStrategy, LocationStrategy locationStrategy, ClassFileLocator classFileLocator, NativeMethodStrategy nativeMethodStrategy, WarmupStrategy warmupStrategy, TransformerDecorator transformerDecorator, InitializationStrategy initializationStrategy, RedefinitionStrategy redefinitionStrategy, RedefinitionStrategy.DiscoveryStrategy redefinitionDiscoveryStrategy, RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator, RedefinitionStrategy.Listener redefinitionListener, RedefinitionStrategy.ResubmissionStrategy redefinitionResubmissionStrategy, InjectionStrategy injectionStrategy, LambdaInstrumentationStrategy lambdaInstrumentationStrategy, DescriptionStrategy descriptionStrategy, FallbackStrategy fallbackStrategy, ClassFileBufferStrategy classFileBufferStrategy, InstallationListener installationListener, RawMatcher ignoreMatcher, List<Transformation> transformations) {
                super(byteBuddy, listener, circularityLock, poolStrategy, typeStrategy, locationStrategy, classFileLocator, nativeMethodStrategy, warmupStrategy, transformerDecorator, initializationStrategy, redefinitionStrategy, redefinitionDiscoveryStrategy, redefinitionBatchAllocator, redefinitionListener, redefinitionResubmissionStrategy, injectionStrategy, lambdaInstrumentationStrategy, descriptionStrategy, fallbackStrategy, classFileBufferStrategy, installationListener, ignoreMatcher, transformations);
            }

            public WithImplicitDiscoveryStrategy with(RedefinitionStrategy.BatchAllocator redefinitionBatchAllocator) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RedefinitionListenable redefineOnly(Class<?>... type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RedefinitionListenable with(RedefinitionStrategy.DiscoveryStrategy redefinitionDiscoveryStrategy) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RedefinitionListenable with(RedefinitionStrategy.Listener redefinitionListener) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public WithoutResubmissionSpecification withResubmission(RedefinitionStrategy.ResubmissionScheduler resubmissionScheduler) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A delegator that applies a resubmission.
             */
            protected class WithResubmission extends Delegator implements WithResubmissionSpecification {

                /**
                 * The resubmission scheduler to use.
                 */
                private final RedefinitionStrategy.ResubmissionScheduler resubmissionScheduler;

                /**
                 * A matcher to determine resubmissions on errors.
                 */
                private final ResubmissionOnErrorMatcher resubmissionOnErrorMatcher;

                /**
                 * A matcher to determine resubmissions without errors.
                 */
                private final ResubmissionImmediateMatcher resubmissionImmediateMatcher;

                /**
                 * Creates a new delegator that applies resubmissions.
                 *
                 * @param resubmissionScheduler        The resubmission scheduler to use.
                 * @param resubmissionOnErrorMatcher   A matcher to determine resubmissions on errors.
                 * @param resubmissionImmediateMatcher A matcher to determine resubmissions without errors.
                 */
                protected WithResubmission(RedefinitionStrategy.ResubmissionScheduler resubmissionScheduler, ResubmissionOnErrorMatcher resubmissionOnErrorMatcher, ResubmissionImmediateMatcher resubmissionImmediateMatcher) {
                    this.resubmissionScheduler = resubmissionScheduler;
                    this.resubmissionOnErrorMatcher = resubmissionOnErrorMatcher;
                    this.resubmissionImmediateMatcher = resubmissionImmediateMatcher;
                }

                @Override
                protected AgentBuilder materialize() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitOnError() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitOnError(ElementMatcher<? super Throwable> exceptionMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitOnError(ElementMatcher<? super Throwable> exceptionMatcher, ElementMatcher<String> typeNameMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitOnError(ElementMatcher<? super Throwable> exceptionMatcher, ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitOnError(ElementMatcher<? super Throwable> exceptionMatcher, ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitOnError(ResubmissionOnErrorMatcher matcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitImmediate() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitImmediate(ElementMatcher<String> typeNameMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitImmediate(ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitImmediate(ElementMatcher<String> typeNameMatcher, ElementMatcher<? super ClassLoader> classLoaderMatcher, ElementMatcher<? super JavaModule> moduleMatcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public WithResubmissionSpecification resubmitImmediate(ResubmissionImmediateMatcher matcher) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }
}
