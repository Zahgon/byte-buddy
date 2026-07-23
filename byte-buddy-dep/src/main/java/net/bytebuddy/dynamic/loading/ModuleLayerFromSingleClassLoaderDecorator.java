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
package net.bytebuddy.dynamic.loading;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.build.AccessControllerPlugin;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.modifier.FieldManifestation;
import net.bytebuddy.description.modifier.Visibility;
import net.bytebuddy.description.module.ModuleDescription;
import net.bytebuddy.description.type.PackageDescription;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.scaffold.subclass.ConstructorStrategy;
import net.bytebuddy.implementation.FieldAccessor;
import net.bytebuddy.implementation.MethodCall;
import net.bytebuddy.implementation.bytecode.assign.Assigner;
import net.bytebuddy.utility.dispatcher.JavaDispatcher;
import net.bytebuddy.utility.nullability.MaybeNull;
import java.io.ByteArrayInputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.security.PrivilegedAction;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static net.bytebuddy.matcher.ElementMatchers.isConstructor;
import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.takesArguments;

/**
 * A simple implementation of a {@link ClassLoaderDecorator} that creates module layers for dynamically
 * generated types using the Java Module System. The module information is resolved from a provided
 * {@code module-info} class. Without such a class, the decoration is omitted.
 */
@HashCodeAndEqualsPlugin.Enhance
public class ModuleLayerFromSingleClassLoaderDecorator implements ClassLoaderDecorator {

    /**
     * A proxy for {@code java.lang.module.ModuleFinder}.
     */
    private static final ModuleFinder MODULE_FINDER = doPrivileged(JavaDispatcher.of(ModuleFinder.class));

    /**
     * A proxy for {@code java.lang.module.ModuleDescriptor}.
     */
    private static final ModuleDescriptor MODULE_DESCRIPTOR = doPrivileged(JavaDispatcher.of(ModuleDescriptor.class));

    /**
     * A proxy for {@code java.lang.ModuleLayer}.
     */
    private static final ModuleLayer MODULE_LAYER = doPrivileged(JavaDispatcher.of(ModuleLayer.class));

    /**
     * A proxy for {@code java.lang.ModuleLayer.Controller}.
     */
    private static final ModuleLayerController MODULE_LAYER_CONTROLLER = doPrivileged(JavaDispatcher.of(ModuleLayerController.class));

    /**
     * A proxy for {@code java.lang.module.Configuration}.
     */
    private static final Configuration CONFIGURATION = doPrivileged(JavaDispatcher.of(Configuration.class));

    /**
     * A proxy for {@code java.util.Optional}.
     */
    private static final Optional OPTIONAL = doPrivileged(JavaDispatcher.of(Optional.class));

    /**
     * A proxy for {@code java.util.stream.Stream}.
     */
    private static final Stream STREAM = doPrivileged(JavaDispatcher.of(Stream.class));

    /**
     * A proxy for {@code java.nio.file.Path}.
     */
    private static final Path PATH = doPrivileged(JavaDispatcher.of(Path.class));

    /**
     * A proxy for the dynamically generated simple module reference class.
     */
    private static final SimpleModuleReference SIMPLE_MODULE_REFERENCE = doPrivileged(JavaDispatcher.of(SimpleModuleReference.class, doPrivileged(SimpleModuleReference.CreationAction.INSTANCE)));

    /**
     * A proxy for the dynamically generated simple module finder class.
     */
    private static final SimpleModuleFinder SIMPLE_MODULE_FINDER = doPrivileged(JavaDispatcher.of(SimpleModuleFinder.class, doPrivileged(SimpleModuleFinder.CreationAction.INSTANCE)));

    /**
     * The class loader to delegate to when types are not handled by the module layer.
     */
    @MaybeNull
    @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
    private final ClassLoader classLoader;

    /**
     * The module layer containing the dynamically created module.
     */
    private final Object moduleLayer;

    /**
     * The name of the module within the module layer.
     */
    private final String name;

    /**
     * The packages that are exported by the module.
     */
    private final Set<String> packages;

    /**
     * Creates a new module layer from module info decorator.
     *
     * @param classLoader The class loader to delegate to when types are not handled by the module layer.
     * @param moduleLayer The module layer containing the dynamically created module.
     * @param name        The name of the module within the module layer.
     * @param packages    The packages that are exported by the module.
     */
    protected ModuleLayerFromSingleClassLoaderDecorator(@MaybeNull ClassLoader classLoader, Object moduleLayer, String name, Set<String> packages) {
        this.classLoader = classLoader;
        this.moduleLayer = moduleLayer;
        this.name = name;
        this.packages = packages;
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

    public boolean isSkipped(TypeDescription typeDescription) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    public ClassLoader apply(TypeDescription typeDescription) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * A factory for creating a single module from a {@code module-info} class file, if available.
     */
    public enum Factory implements ClassLoaderDecorator.Factory {

        /**
         * The singleton instance of this factory.
         */
        INSTANCE;

        public ClassLoaderDecorator make(@MaybeNull ClassLoader classLoader, Map<String, byte[]> typeDefinitions) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A proxy for the {@code java.lang.module.ModuleDescriptor} type.
     */
    @JavaDispatcher.Proxied("java.lang.module.ModuleDescriptor")
    protected interface ModuleDescriptor {

        /**
         * Resolves an input stream to a module descriptor.
         *
         * @param inputStream The input stream of the class file of the module.
         * @return A suitable module description.
         * @throws IOException If an I/O exception occurs.
         */
        @JavaDispatcher.IsStatic
        Object read(InputStream inputStream) throws IOException;

        /**
         * Returns the name of the given module descriptor.
         *
         * @param value The module descriptor.
         * @return The module name.
         */
        String name(Object value);

        /**
         * Returns the packages of the given module descriptor.
         *
         * @param value The module descriptor.
         * @return The included packages.
         */
        Set<String> packages(Object value);
    }

    /**
     * A proxy for the {@code java.lang.ModuleLayer} type.
     */
    @JavaDispatcher.Proxied("java.lang.ModuleLayer")
    protected interface ModuleLayer {

        /**
         * Returns the boot module layer.
         *
         * @return The boot module layer.
         */
        @JavaDispatcher.IsStatic
        Object boot();

        /**
         * Defines modules with a single class loader.
         *
         * @param configuration The module configuration.
         * @param moduleLayers  The parent module layers.
         * @param classLoaders  The class loader to use.
         * @return The created module layer controller.
         */
        @JavaDispatcher.IsStatic
        Object defineModulesWithOneLoader(@JavaDispatcher.Proxied("java.lang.module.Configuration") Object configuration, List<?> moduleLayers, @MaybeNull ClassLoader classLoaders);

        /**
         * Returns the configuration of the given module layer.
         *
         * @param value The module layer.
         * @return The module layer's configuration.
         */
        Object configuration(Object value);

        /**
         * Finds the class loader for a named module.
         *
         * @param value The module layer.
         * @param name  The module name.
         * @return The class loader for the module or {@code null} if not found.
         */
        @MaybeNull
        ClassLoader findLoader(Object value, String name);
    }

    /**
     * A proxy for the {@code java.lang.ModuleLayer.Controller} type.
     */
    @JavaDispatcher.Proxied("java.lang.ModuleLayer$Controller")
    protected interface ModuleLayerController {

        /**
         * Returns the module layer associated with this controller.
         *
         * @param value The module layer controller.
         * @return The associated module layer.
         */
        Object layer(Object value);
    }

    /**
     * A proxy for the {@code java.lang.module.Configuration} type.
     */
    @JavaDispatcher.Proxied("java.lang.module.Configuration")
    protected interface Configuration {

        /**
         * Resolves a module configuration.
         *
         * @param value  The base configuration.
         * @param before The module finder to search before the system module finder.
         * @param after  The module finder to search after the system module finder.
         * @param roots  The module names to resolve.
         * @return The resolved configuration.
         */
        Object resolve(Object value, @JavaDispatcher.Proxied("java.lang.module.ModuleFinder") Object before, @JavaDispatcher.Proxied("java.lang.module.ModuleFinder") Object after, Collection<String> roots);
    }

    /**
     * A proxy for the {@code java.lang.module.ModuleFinder} type.
     */
    @JavaDispatcher.Proxied("java.lang.module.ModuleFinder")
    protected interface ModuleFinder {

        /**
         * Creates a module finder from the given paths.
         *
         * @param path The paths to search for modules.
         * @return A module finder for the given paths.
         */
        @JavaDispatcher.IsStatic
        Object of(@JavaDispatcher.Proxied("java.nio.file.Path") Object[] path);
    }

    /**
     * A proxy for the {@code java.nio.file.Path} type.
     */
    @JavaDispatcher.Proxied("java.nio.file.Path")
    protected interface Path {

        /**
         * Creates an array of paths with the given length.
         *
         * @param length The length of the path array.
         * @return An array of paths with the specified length.
         */
        @JavaDispatcher.Container
        Object[] of(int length);
    }

    /**
     * A proxy for the dynamically generated {@code SimpleModuleReference} type.
     */
    @JavaDispatcher.Proxied("net.bytebuddy.dynamic.loading.SimpleModuleReference")
    protected interface SimpleModuleReference {

        /**
         * Creates a new instance of the simple module reference.
         *
         * @param moduleDescriptor The module descriptor.
         * @param location         The module location URI or {@code null}.
         * @param types            The map of type names to their byte representations.
         * @return A new simple module reference instance.
         */
        @JavaDispatcher.IsConstructor
        Object newInstance(@JavaDispatcher.Proxied("java.lang.module.ModuleDescriptor") Object moduleDescriptor, @MaybeNull URI location, Map<String, byte[]> types);

        /**
         * An action to create {@code net.bytebuddy.dynamic.loading.SimpleModuleReference}.
         */
        enum CreationAction implements PrivilegedAction<ClassLoader> {

            /**
             * The singleton instance.
             */
            INSTANCE;

            @MaybeNull
            @SuppressFBWarnings(value = "REC_CATCH_EXCEPTION", justification = "Exception should not be rethrown but return null.")
            public ClassLoader run() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A proxy for the dynamically generated {@code SimpleModuleFinder} type.
     */
    @JavaDispatcher.Proxied("net.bytebuddy.dynamic.loading.SimpleModuleFinder")
    protected interface SimpleModuleFinder {

        /**
         * Creates a new instance of the simple module finder.
         *
         * @param name            The module name.
         * @param moduleReference The module reference.
         * @return A new simple module finder instance.
         */
        @JavaDispatcher.IsConstructor
        Object newInstance(String name, Object moduleReference);

        /**
         * An action to create {@code net.bytebuddy.dynamic.loading.SimpleModuleFinder}.
         */
        enum CreationAction implements PrivilegedAction<ClassLoader> {

            /**
             * The singleton instance.
             */
            INSTANCE;

            @MaybeNull
            @SuppressFBWarnings(value = "REC_CATCH_EXCEPTION", justification = "Exception should not be rethrown but return null.")
            public ClassLoader run() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A proxy for the {@code java.util.Optional} type.
     */
    @JavaDispatcher.Proxied("java.util.Optional")
    protected interface Optional {

        /**
         * Creates an optional containing the given value.
         *
         * @param value The value to wrap.
         * @return An optional containing the value.
         */
        @JavaDispatcher.IsStatic
        Object of(Object value);

        /**
         * Creates an empty optional.
         *
         * @return An empty optional.
         */
        @JavaDispatcher.IsStatic
        Object empty();
    }

    /**
     * A proxy for the {@code java.util.stream.Stream} type.
     */
    @JavaDispatcher.Proxied("java.util.stream.Stream")
    protected interface Stream {

        /**
         * Creates an empty stream.
         *
         * @return An empty stream.
         */
        @JavaDispatcher.IsStatic
        Object empty();
    }

    /**
     * An abstract implementation of a module reader that provides access to dynamically generated types.
     * <p>
     * This class serves as a base for creating module readers that can handle byte code representations
     * of classes within a module. It implements the {@link Closeable} interface but provides an empty
     * implementation for the close method.
     */
    public abstract static class AbstractModuleReader implements Closeable {

        /**
         * The map containing type names and their byte representations.
         */
        private final Map<String, byte[]> types;

        /**
         * Creates a new abstract module reader.
         *
         * @param types The map of type names to their byte representations.
         */
        protected AbstractModuleReader(Map<String, byte[]> types) {
            this.types = types;
        }

        protected Object doFind(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected Object doList() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected Object doOpen(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void close() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * An abstract implementation of a module finder that can locate specific modules.
     * <p>
     * This class provides the base functionality for finding modules based on their names
     * and serves as a foundation for creating custom module finders.
     */
    public abstract static class AbstractModuleFinder {

        /**
         * The name of the module this finder can locate.
         */
        private final String name;

        /**
         * The module reference for the module this finder manages.
         */
        private final Object moduleReference;

        /**
         * Creates a new abstract module finder.
         *
         * @param name            The name of the module.
         * @param moduleReference The module reference.
         */
        protected AbstractModuleFinder(String name, Object moduleReference) {
            this.name = name;
            this.moduleReference = moduleReference;
        }

        @MaybeNull
        protected Object doFind(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected Set<?> doFindAll() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
