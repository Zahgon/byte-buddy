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
package net.bytebuddy.pool;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.CachedReturnPlugin;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.TypeVariableSource;
import net.bytebuddy.description.annotation.AnnotationDescription;
import net.bytebuddy.description.annotation.AnnotationList;
import net.bytebuddy.description.annotation.AnnotationValue;
import net.bytebuddy.description.enumeration.EnumerationDescription;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.field.FieldList;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.method.ParameterList;
import net.bytebuddy.description.module.ModuleDescription;
import net.bytebuddy.description.type.PackageDescription;
import net.bytebuddy.description.type.RecordComponentDescription;
import net.bytebuddy.description.type.RecordComponentList;
import net.bytebuddy.description.type.TypeDefinition;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.implementation.bytecode.StackSize;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.utility.AsmClassReader;
import net.bytebuddy.utility.JavaType;
import net.bytebuddy.utility.OpenedClassReader;
import net.bytebuddy.utility.nullability.AlwaysNull;
import net.bytebuddy.utility.nullability.MaybeNull;
import net.bytebuddy.utility.nullability.UnknownNull;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.ModuleVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.RecordComponentVisitor;
import org.objectweb.asm.Type;
import org.objectweb.asm.TypePath;
import org.objectweb.asm.TypeReference;
import org.objectweb.asm.signature.SignatureReader;
import org.objectweb.asm.signature.SignatureVisitor;
import javax.annotation.Nonnull;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.ref.SoftReference;
import java.lang.reflect.GenericSignatureFormatError;
import java.lang.reflect.MalformedParameterizedTypeException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;
import static net.bytebuddy.matcher.ElementMatchers.hasDescriptor;
import static net.bytebuddy.matcher.ElementMatchers.hasMethodName;
import static net.bytebuddy.matcher.ElementMatchers.is;
import static net.bytebuddy.matcher.ElementMatchers.named;

/**
 * A type pool allows the retrieval of {@link TypeDescription} by its name.
 */
public interface TypePool {

    /**
     * Locates and describes the given type by its name.
     *
     * @param name The name of the type to describe. The name is to be written as when calling {@link Class#getName()}.
     * @return A resolution of the type to describe. If the type to be described was found, the returned
     * {@link net.bytebuddy.pool.TypePool.Resolution} represents this type. Otherwise, an illegal resolution is returned.
     */
    Resolution describe(String name);

    /**
     * Clears this type pool's cache.
     */
    void clear();

    /**
     * A resolution of a {@link net.bytebuddy.pool.TypePool} which was queried for a description.
     */
    interface Resolution {

        /**
         * Determines if this resolution represents a fully-resolved {@link TypeDescription}.
         *
         * @return {@code true} if the queried type could be resolved.
         */
        boolean isResolved();

        /**
         * Resolves this resolution to a {@link TypeDescription}. If this resolution is unresolved, this
         * method throws an exception either upon invoking this method or upon invoking at least one method
         * of the returned type description.
         *
         * @return The type description that is represented by this resolution.
         * @throws NoSuchTypeException If this resolution is unresolved.
         */
        TypeDescription resolve();

        /**
         * A simple resolution that represents a given {@link TypeDescription}.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Simple implements Resolution {

            /**
             * The represented type description.
             */
            private final TypeDescription typeDescription;

            /**
             * Creates a new successful resolution of a given type description.
             *
             * @param typeDescription The represented type description.
             */
            public Simple(TypeDescription typeDescription) {
                this.typeDescription = typeDescription;
            }

            public boolean isResolved() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A canonical representation of a non-successful resolution of a {@link net.bytebuddy.pool.TypePool}.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Illegal implements Resolution {

            /**
             * The name of the unresolved type.
             */
            private final String name;

            /**
             * Creates a new illegal resolution.
             *
             * @param name The name of the unresolved type.
             */
            public Illegal(String name) {
                this.name = name;
            }

            public boolean isResolved() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An exception that indicates that a {@link TypePool} could not resolve a {@link TypeDescription} for a given name.
         */
        class NoSuchTypeException extends IllegalStateException {

            /**
             * The serial version UID.
             */
            private static final long serialVersionUID = 1L;

            /**
             * The name of the type that could not be resolved.
             */
            private final String name;

            /**
             * Creates a new exception to indicate an unresolved type.
             *
             * @param name The name of the type that could not be resolved.
             */
            public NoSuchTypeException(String name) {
                super("Cannot resolve type description for " + name);
                this.name = name;
            }

            public String getName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A cache provider for a {@link net.bytebuddy.pool.TypePool}.
     */
    interface CacheProvider {

        /**
         * The value that is returned on a cache-miss.
         */
        @AlwaysNull
        Resolution UNRESOLVED = null;

        /**
         * Attempts to find a resolution in this cache.
         *
         * @param name The name of the type to describe.
         * @return A resolution of the type or {@code null} if no such resolution can be found in the cache.
         */
        @MaybeNull
        Resolution find(String name);

        /**
         * Registers a resolution in this cache. If a resolution to the given name already exists in the
         * cache, it should be discarded.
         *
         * @param name       The name of the type that is to be registered.
         * @param resolution The resolution to register.
         * @return The oldest version of a resolution that is currently registered in the cache which might
         * be the given resolution or another resolution that was previously registered.
         */
        Resolution register(String name, Resolution resolution);

        /**
         * Clears this cache.
         */
        void clear();

        /**
         * A non-operational cache that does not store any type descriptions.
         */
        enum NoOp implements CacheProvider {

            /**
             * The singleton instance.
             */
            INSTANCE;

            @MaybeNull
            public Resolution find(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Resolution register(String name, Resolution resolution) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void clear() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A simple, thread-safe type cache based on a {@link java.util.concurrent.ConcurrentHashMap}.
         */
        class Simple implements CacheProvider {

            /**
             * A map containing all cached resolutions by their names.
             */
            private final ConcurrentMap<String, Resolution> storage;

            /**
             * Creates a new simple cache.
             */
            public Simple() {
                this(new ConcurrentHashMap<String, Resolution>());
            }

            /**
             * Creates a new simple cache.
             *
             * @param storage A map that is used for locating and storing resolutions.
             */
            public Simple(ConcurrentMap<String, Resolution> storage) {
                this.storage = storage;
            }

            public static CacheProvider withObjectType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Resolution find(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Resolution register(String name, Resolution resolution) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void clear() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ConcurrentMap<String, Resolution> getStorage() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A {@link Simple} cache provider that clears its storage if the heap is filled, by using a soft reference.
             */
            public static class UsingSoftReference implements CacheProvider {

                /**
                 * A reference for the actual cache provider.
                 */
                private final AtomicReference<SoftReference<Simple>> delegate;

                /**
                 * Creates a softly referenced {@link Simple} cache provider.
                 */
                public UsingSoftReference() {
                    delegate = new AtomicReference<SoftReference<Simple>>(new SoftReference<Simple>(new Simple()));
                }

                @MaybeNull
                public Resolution find(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Resolution register(String name, Resolution resolution) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void clear() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A cache provider wrapper that avoids caching illegal resolutions so that future lookups can be reattempted.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class WithIllegalResolutionReattempt implements CacheProvider {

            /**
             * The delegated cache provider.
             */
            private final CacheProvider delegate;

            /**
             * Creates a new cache provider that suppresses caching of illegal resolutions.
             *
             * @param delegate The cache provider to delegate to.
             */
            public WithIllegalResolutionReattempt(CacheProvider delegate) {
                this.delegate = delegate;
            }

            public static CacheProvider of(CacheProvider cacheProvider) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Resolution find(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Resolution register(String name, Resolution resolution) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void clear() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A discriminating cache provider that delegates a type name to one of two caches.
         */
        class Discriminating implements CacheProvider {

            /**
             * The matcher that determines which cache to use.
             */
            private final ElementMatcher<String> matcher;

            /**
             * The cache provider to use for matched types.
             */
            private final CacheProvider matched;

            /**
             * The cache provider to use for unmatched types.
             */
            private final CacheProvider unmatched;

            /**
             * Creates a new discriminating cache provider.
             *
             * @param matcher   The matcher that determines which cache to use.
             * @param matched   The cache provider to use for matched types.
             * @param unmatched The cache provider to use for unmatched types.
             */
            public Discriminating(ElementMatcher<String> matcher, CacheProvider matched, CacheProvider unmatched) {
                this.matcher = matcher;
                this.matched = matched;
                this.unmatched = unmatched;
            }

            @MaybeNull
            public Resolution find(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Resolution register(String name, Resolution resolution) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void clear() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * An empty type pool that cannot describe any type.
     */
    enum Empty implements TypePool {

        /**
         * The singleton instance.
         */
        INSTANCE;

        public Resolution describe(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void clear() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A base implementation of a {@link net.bytebuddy.pool.TypePool} that is managing a cache provider and
     * that handles the description of array and primitive types.
     */
    @HashCodeAndEqualsPlugin.Enhance
    abstract class AbstractBase implements TypePool {

        /**
         * A map of primitive types by their name.
         */
        protected static final Map<String, TypeDescription> PRIMITIVE_TYPES;

        /**
         * A map of primitive types by their descriptor.
         */
        protected static final Map<String, String> PRIMITIVE_DESCRIPTORS;

        /*
         * Initializes the maps of primitive type names and descriptors.
         */
        static {
            Map<String, TypeDescription> primitiveTypes = new HashMap<String, TypeDescription>();
            Map<String, String> primitiveDescriptors = new HashMap<String, String>();
            for (Class<?> type : new Class<?>[] { boolean.class, byte.class, short.class, char.class, int.class, long.class, float.class, double.class, void.class }) {
                primitiveTypes.put(type.getName(), TypeDescription.ForLoadedType.of(type));
                primitiveDescriptors.put(Type.getDescriptor(type), type.getName());
            }
            PRIMITIVE_TYPES = Collections.unmodifiableMap(primitiveTypes);
            PRIMITIVE_DESCRIPTORS = Collections.unmodifiableMap(primitiveDescriptors);
        }

        /**
         * The cache provider of this instance.
         */
        protected final CacheProvider cacheProvider;

        /**
         * Creates a new instance.
         *
         * @param cacheProvider The cache provider to be used.
         */
        protected AbstractBase(CacheProvider cacheProvider) {
            this.cacheProvider = cacheProvider;
        }

        public Resolution describe(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected Resolution doCache(String name, Resolution resolution) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void clear() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Determines a resolution to a non-primitive, non-array type.
         *
         * @param name The name of the type to describe.
         * @return A resolution to the type to describe.
         */
        protected abstract Resolution doDescribe(String name);

        /**
         * A lazy representation of the component type of an array.
         */
        protected interface ComponentTypeReference {

            /**
             * Indicates that no component type is defined for the property.
             */
            @MaybeNull
            String NO_ARRAY = null;

            /**
             * Lazily resolves the binary name of the array component type of an annotation value.
             *
             * @return The binary name of the component type of the array or {@code null} if the referenced type is not an array.
             */
            @MaybeNull
            String resolve();
        }

        /**
         * Implements a hierarchical view of type pools, similarly to class loader hierarchies. For every lookup, the parent type pool
         * is asked first if it can resolve a type. Only if the parent (and potentially its parents) are unable to resolve a type,
         * this instance is queried for a type description.
         */
        @HashCodeAndEqualsPlugin.Enhance
        public abstract static class Hierarchical extends AbstractBase {

            /**
             * The parent type pool.
             */
            private final TypePool parent;

            /**
             * Creates a hierarchical type pool.
             *
             * @param cacheProvider The cache provider to be used.
             * @param parent        The parent type pool to be used.
             */
            protected Hierarchical(CacheProvider cacheProvider, TypePool parent) {
                super(cacheProvider);
                this.parent = parent;
            }

            public Resolution describe(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void clear() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A resolution for a type that, if resolved, represents an array type.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected static class ArrayTypeResolution implements Resolution {

            /**
             * The underlying resolution that is represented by this instance.
             */
            private final Resolution resolution;

            /**
             * The arity of the represented array.
             */
            private final int arity;

            /**
             * Creates a wrapper for another resolution that, if resolved, represents an array type.
             *
             * @param resolution The underlying resolution that is represented by this instance.
             * @param arity      The arity of the represented array.
             */
            protected ArrayTypeResolution(Resolution resolution, int arity) {
                this.resolution = resolution;
                this.arity = arity;
            }

            protected static Resolution of(Resolution resolution, int arity) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isResolved() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * <p>
     * A default implementation of a {@link net.bytebuddy.pool.TypePool} that models binary data in the Java byte code format
     * into a {@link TypeDescription}. The data lookup is delegated to a {@link net.bytebuddy.dynamic.ClassFileLocator}.
     * </p>
     * <p>
     * {@link Resolution}s that are produced by this type pool are either fully resolved or not resolved at all.
     * </p>
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Default extends AbstractBase.Hierarchical {

        /**
         * Indicates that a visited method should be ignored.
         */
        @AlwaysNull
        private static final MethodVisitor IGNORE_METHOD = null;

        /**
         * The locator to query for finding binary data of a type.
         */
        protected final ClassFileLocator classFileLocator;

        /**
         * The reader mode to apply by this default type pool.
         */
        protected final ReaderMode readerMode;

        /**
         * The class reader factory to use.
         */
        protected final AsmClassReader.Factory classReaderFactory;

        /**
         * Creates a new default type pool without a parent pool.
         *
         * @param cacheProvider    The cache provider to be used.
         * @param classFileLocator The class file locator to be used.
         * @param readerMode       The reader mode to apply by this default type pool.
         */
        public Default(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode) {
            this(cacheProvider, classFileLocator, readerMode, Empty.INSTANCE);
        }

        /**
         * Creates a new default type pool.
         *
         * @param cacheProvider    The cache provider to be used.
         * @param classFileLocator The class file locator to be used.
         * @param readerMode       The reader mode to apply by this default type pool.
         * @param parentPool       The parent type pool.
         */
        public Default(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, TypePool parentPool) {
            this(cacheProvider, classFileLocator, readerMode, AsmClassReader.Factory.Default.IMPLICIT, parentPool);
        }

        /**
         * Creates a new default type pool that uses an explicit class reader factory.
         *
         * @param cacheProvider      The cache provider to be used.
         * @param classFileLocator   The class file locator to be used.
         * @param readerMode         The reader mode to apply by this default type pool.
         * @param classReaderFactory The class reader factory to use.
         */
        public Default(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, AsmClassReader.Factory classReaderFactory) {
            this(cacheProvider, classFileLocator, readerMode, classReaderFactory, Empty.INSTANCE);
        }

        /**
         * Creates a new default type pool.
         *
         * @param cacheProvider      The cache provider to be used.
         * @param classFileLocator   The class file locator to be used.
         * @param readerMode         The reader mode to apply by this default type pool.
         * @param classReaderFactory The class reader factory to use.
         * @param parentPool         The parent type pool.
         */
        public Default(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, AsmClassReader.Factory classReaderFactory, TypePool parentPool) {
            super(cacheProvider, parentPool);
            this.classFileLocator = classFileLocator;
            this.readerMode = readerMode;
            this.classReaderFactory = classReaderFactory;
        }

        public static TypePool ofSystemLoader() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypePool ofPlatformLoader() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypePool ofBootLoader() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypePool of(@MaybeNull ClassLoader classLoader) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypePool of(ClassFileLocator classFileLocator) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        protected Resolution doDescribe(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected TypeDescription doParse(AsmClassReader classReader) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Determines the granularity of the class file parsing that is conducted by a {@link net.bytebuddy.pool.TypePool.Default}.
         */
        public enum ReaderMode {

            /**
             * The extended reader mode parses the code segment of each method in order to detect parameter names
             * that are only stored in a method's debugging information but are not explicitly included.
             */
            EXTENDED(ClassReader.SKIP_FRAMES),
            /**
             * The fast reader mode skips the code segment of each method and cannot detect parameter names that are
             * only contained within the debugging information. This mode still detects explicitly included method
             * parameter names.
             */
            FAST(ClassReader.SKIP_CODE);

            /**
             * The flags to provide to a {@link ClassReader} for parsing a file.
             */
            private final int flags;

            /**
             * Creates a new reader mode constant.
             *
             * @param flags The flags to provide to a {@link ClassReader} for parsing a file.
             */
            ReaderMode(int flags) {
                this.flags = flags;
            }

            protected int getFlags() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isExtended() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * <p>
         * A variant of {@link TypePool.Default} that resolves type descriptions lazily. A lazy resolution respects this type
         * pool's {@link CacheProvider} but requeries this cache pool for every access of a property of a {@link TypeDescription}.
         * </p>
         * <p>
         * {@link Resolution}s of this type pool are only fully resolved if a property that is not the type's name is required.
         * </p>
         */
        @HashCodeAndEqualsPlugin.Enhance
        public static class WithLazyResolution extends Default {

            /**
             * The mode of lazy resolution.
             */
            private final LazinessMode lazinessMode;

            /**
             * Creates a new default type pool with lazy resolution and without a parent pool.
             *
             * @param cacheProvider    The cache provider to be used.
             * @param classFileLocator The class file locator to be used.
             * @param readerMode       The reader mode to apply by this default type pool.
             */
            public WithLazyResolution(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode) {
                this(cacheProvider, classFileLocator, readerMode, LazinessMode.NAME);
            }

            /**
             * Creates a new default type pool with lazy resolution.
             *
             * @param cacheProvider    The cache provider to be used.
             * @param classFileLocator The class file locator to be used.
             * @param readerMode       The reader mode to apply by this default type pool.
             * @param parentPool       The parent type pool.
             */
            public WithLazyResolution(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, TypePool parentPool) {
                this(cacheProvider, classFileLocator, readerMode, parentPool, LazinessMode.NAME);
            }

            /**
             * Creates a new default type pool that uses an explicit class reader factory with lazy resolution.
             *
             * @param cacheProvider      The cache provider to be used.
             * @param classFileLocator   The class file locator to be used.
             * @param readerMode         The reader mode to apply by this default type pool.
             * @param classReaderFactory The class reader factory to use.
             */
            public WithLazyResolution(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, AsmClassReader.Factory classReaderFactory) {
                this(cacheProvider, classFileLocator, readerMode, classReaderFactory, LazinessMode.NAME);
            }

            /**
             * Creates a new default type pool that uses an explicit class reader factory with lazy resolution.
             *
             * @param cacheProvider      The cache provider to be used.
             * @param classFileLocator   The class file locator to be used.
             * @param readerMode         The reader mode to apply by this default type pool.
             * @param classReaderFactory The class reader factory to use.
             * @param parentPool         The parent type pool.
             */
            public WithLazyResolution(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, AsmClassReader.Factory classReaderFactory, TypePool parentPool) {
                this(cacheProvider, classFileLocator, readerMode, classReaderFactory, parentPool, LazinessMode.NAME);
            }

            /**
             * Creates a new default type pool with lazy resolution and without a parent pool.
             *
             * @param cacheProvider    The cache provider to be used.
             * @param classFileLocator The class file locator to be used.
             * @param readerMode       The reader mode to apply by this default type pool.
             * @param lazinessMode     The mode of lazy resolution.
             */
            public WithLazyResolution(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, LazinessMode lazinessMode) {
                super(cacheProvider, classFileLocator, readerMode);
                this.lazinessMode = lazinessMode;
            }

            /**
             * Creates a new default type pool with lazy resolution.
             *
             * @param cacheProvider    The cache provider to be used.
             * @param classFileLocator The class file locator to be used.
             * @param readerMode       The reader mode to apply by this default type pool.
             * @param parentPool       The parent type pool.
             * @param lazinessMode     The mode of lazy resolution.
             */
            public WithLazyResolution(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, TypePool parentPool, LazinessMode lazinessMode) {
                super(cacheProvider, classFileLocator, readerMode, parentPool);
                this.lazinessMode = lazinessMode;
            }

            /**
             * Creates a new default type pool that uses an explicit class reader factory with lazy resolution.
             *
             * @param cacheProvider      The cache provider to be used.
             * @param classFileLocator   The class file locator to be used.
             * @param readerMode         The reader mode to apply by this default type pool.
             * @param classReaderFactory The class reader factory to use.
             * @param lazinessMode       The mode of lazy resolution.
             */
            public WithLazyResolution(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, AsmClassReader.Factory classReaderFactory, LazinessMode lazinessMode) {
                super(cacheProvider, classFileLocator, readerMode, classReaderFactory);
                this.lazinessMode = lazinessMode;
            }

            /**
             * Creates a new default type pool that uses an explicit class reader factory with lazy resolution.
             *
             * @param cacheProvider      The cache provider to be used.
             * @param classFileLocator   The class file locator to be used.
             * @param readerMode         The reader mode to apply by this default type pool.
             * @param classReaderFactory The class reader factory to use.
             * @param parentPool         The parent type pool.
             * @param lazinessMode       The mode of lazy resolution.
             */
            public WithLazyResolution(CacheProvider cacheProvider, ClassFileLocator classFileLocator, ReaderMode readerMode, AsmClassReader.Factory classReaderFactory, TypePool parentPool, LazinessMode lazinessMode) {
                super(cacheProvider, classFileLocator, readerMode, classReaderFactory, parentPool);
                this.lazinessMode = lazinessMode;
            }

            public static TypePool ofSystemLoader() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static TypePool ofPlatformLoader() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static TypePool ofBootLoader() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static TypePool of(@MaybeNull ClassLoader classLoader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static TypePool of(ClassFileLocator classFileLocator) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected Resolution doDescribe(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected TypeDescription doParse(AsmClassReader classReader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected Resolution doCache(String name, Resolution resolution) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected Resolution doResolve(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Describes the mode of lazy resolution to apply.
             */
            public enum LazinessMode {

                /**
                 * Only resolves the name lazily, but resolves the full class file otherwise.
                 */
                NAME,
                /**
                 * Resolves the name lazily, and does not parse the entire class file as long as only the non-generic
                 * names of super class and interfaces, as well as class flags are read.
                 */
                EXTENDED
            }

            /**
             * A lazy resolution of a type that the enclosing type pool attempts to resolve.
             */
            @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
            protected class LazyResolution implements Resolution {

                /**
                 * The type's name.
                 */
                private final String name;

                /**
                 * Creates a new lazy resolution.
                 *
                 * @param name The type's name.
                 */
                protected LazyResolution(String name) {
                    this.name = name;
                }

                public boolean isResolved() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy type description that resolves any property that is not the name only when requested.
             */
            protected class LazyTypeDescription extends TypeDescription.AbstractBase.OfSimpleType.WithDelegation {

                /**
                 * The type's name.
                 */
                private final String name;

                /**
                 * Creates a new lazy type description.
                 *
                 * @param name The type's name.
                 */
                protected LazyTypeDescription(String name) {
                    this.name = name;
                }

                public String getName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                @CachedReturnPlugin.Enhance("delegate")
                protected TypeDescription delegate() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * Represents a type description where the class file is only fully parsed if a complex property is resolved.
             */
            protected class ExtendedLazyTypeDescription extends TypeDescription.AbstractBase.OfSimpleType.WithDelegation {

                /**
                 * The current delegate for resolving possibly short-wired class files.
                 */
                private Delegate delegate;

                /**
                 * Creates a new extended lazy type resolution.
                 *
                 * @param classReader The ASM class reader to represent.
                 */
                protected ExtendedLazyTypeDescription(AsmClassReader classReader) {
                    delegate = new UnresolvedDelegate(classReader);
                }

                public String getName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean isAbstract() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean isInterface() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean isEnum() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean isAnnotation() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                @MaybeNull
                public Generic getSuperClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public TypeList.Generic getInterfaces() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected TypeDescription delegate() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A delegate representing a possibly unparsed class file.
                 */
                private abstract class Delegate {

                    /**
                     * Returns the name of the represented class.
                     *
                     * @return The name of the represented class.
                     */
                    protected abstract String getName();

                    /**
                     * Returns the modifiers of the represented class.
                     *
                     * @return The modifiers of the represented class.
                     */
                    protected abstract int getModifiers();

                    /**
                     * Returns the generic super class of the represented class or {@code null} if none exists.
                     *
                     * @return The generic super class of the represented class or {@code null} if none exists.
                     */
                    @MaybeNull
                    protected abstract Generic getSuperClass();

                    /**
                     * Returns a list of generic interfaces of the represented class.
                     *
                     * @return A list of generic interfaces of the represented class.
                     */
                    protected abstract TypeList.Generic getInterfaces();

                    /**
                     * Returns a resolved version of this delegate.
                     *
                     * @return A resolved version of this delegate.
                     */
                    protected abstract ResolvedDelegate resolve();
                }

                /**
                 * A unresolved delegate that has not parsed the class file.
                 */
                private class UnresolvedDelegate extends Delegate {

                    /**
                     * The represented ASM class reader.
                     */
                    private final AsmClassReader classReader;

                    /**
                     * Creates an unresolved delegated.
                     *
                     * @param classReader The represented ASM class reader.
                     */
                    private UnresolvedDelegate(AsmClassReader classReader) {
                        this.classReader = classReader;
                    }

                    @Override
                    public String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    public int getModifiers() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @MaybeNull
                    public Generic getSuperClass() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    public TypeList.Generic getInterfaces() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected ResolvedDelegate resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A resolved version of a delegate where the class file was fully parsed.
                 */
                private class ResolvedDelegate extends Delegate {

                    /**
                     * The represented type description.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * Creates a new resolved version of a delegate.
                     *
                     * @param typeDescription The represented type description.
                     */
                    private ResolvedDelegate(TypeDescription typeDescription) {
                        this.typeDescription = typeDescription;
                    }

                    public TypeDescription getTypeDescription() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    public String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    public int getModifiers() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @MaybeNull
                    public Generic getSuperClass() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    public TypeList.Generic getInterfaces() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected ResolvedDelegate resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * Represents a lazy super class of a type description with extended laziness.
                 */
                private class LazySuperClass extends Generic.LazyProjection.WithLazyNavigation {

                    /**
                     * The super class's internal name.
                     */
                    private final String internalName;

                    /**
                     * Creates a lazy super class.
                     *
                     * @param internalName The super class's internal name.
                     */
                    protected LazySuperClass(String internalName) {
                        this.internalName = internalName;
                    }

                    @Override
                    @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Cannot be null if super class was resolved directly.")
                    protected Generic resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeDescription asErasure() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * Represents a lazy interface of an extended lazy type description.
                 */
                private class LazyInterface extends Generic.LazyProjection.WithLazyNavigation {

                    /**
                     * The internal name of the represented interface.
                     */
                    private final String internalName;

                    /**
                     * The index of the interface as supplied by the enclosing lazy type description.
                     */
                    private final int index;

                    /**
                     * Creates a lazy interface of an extended lazy type description.
                     *
                     * @param internalName The internal name of the represented interface.
                     * @param index        The index of the interface as supplied by the enclosing lazy type description.
                     */
                    protected LazyInterface(String internalName, int index) {
                        this.internalName = internalName;
                        this.index = index;
                    }

                    @Override
                    protected Generic resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeDescription asErasure() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * Creates a list of lazy interfaces of an extended lazy type description.
                 */
                private class LazyInterfaceList extends TypeList.Generic.AbstractBase {

                    /**
                     * The internal names of the extended lazy type description.
                     */
                    private final List<String> internalNames;

                    /**
                     * Creates a list of lazy interfaces of an extended lazy type description.
                     *
                     * @param internalNames The internal names of the extended lazy type description.
                     */
                    protected LazyInterfaceList(List<String> internalNames) {
                        this.internalNames = internalNames;
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }

        /**
         * An annotation registrant implements a visitor pattern for reading an unknown amount of values of annotations.
         */
        protected interface AnnotationRegistrant {

            /**
             * Registers an annotation value.
             *
             * @param name            The name of the annotation value.
             * @param annotationValue The value of the annotation.
             */
            void register(String name, AnnotationValue<?, ?> annotationValue);

            /**
             * Called once all annotation values are visited.
             */
            void onComplete();

            /**
             * An abstract base implementation of an annotation registrant.
             */
            abstract class AbstractBase implements AnnotationRegistrant {

                /**
                 * The annotation descriptor.
                 */
                private final String descriptor;

                /**
                 * The values that were collected so far.
                 */
                private final Map<String, AnnotationValue<?, ?>> values;

                /**
                 * Creates a new annotation registrant.
                 *
                 * @param descriptor The annotation descriptor.
                 */
                protected AbstractBase(String descriptor) {
                    this.descriptor = descriptor;
                    values = new HashMap<String, AnnotationValue<?, ?>>();
                }

                public void register(String name, AnnotationValue<?, ?> annotationValue) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Returns the token list for this collector.
                 *
                 * @return The token list for this collector.
                 */
                protected abstract List<LazyTypeDescription.AnnotationToken> getTokens();

                /**
                 * A base implementation for a collector for a type variable.
                 */
                protected abstract static class ForTypeVariable extends AbstractBase {

                    /**
                     * The type variable's type path.
                     */
                    private final String typePath;

                    /**
                     * Creates a new annotation collector.
                     *
                     * @param descriptor The annotation descriptor.
                     * @param typePath   The type variable's type path.
                     */
                    protected ForTypeVariable(String descriptor, @MaybeNull TypePath typePath) {
                        super(descriptor);
                        this.typePath = typePath == null ? LazyTypeDescription.GenericTypeToken.EMPTY_TYPE_PATH : typePath.toString();
                    }

                    @Override
                    protected List<LazyTypeDescription.AnnotationToken> getTokens() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * Returns this collector's path map.
                     *
                     * @return This collector's path map.
                     */
                    protected abstract Map<String, List<LazyTypeDescription.AnnotationToken>> getPathMap();

                    /**
                     * A base implementation for a collector for a type variable with an index.
                     */
                    protected abstract static class WithIndex extends AbstractBase.ForTypeVariable {

                        /**
                         * The type variable's index.
                         */
                        private final int index;

                        /**
                         * Creates a new annotation collector.
                         *
                         * @param descriptor The annotation descriptor.
                         * @param typePath   The type variable's type path.
                         * @param index      The type variable's index.
                         */
                        protected WithIndex(String descriptor, @MaybeNull TypePath typePath, int index) {
                            super(descriptor, typePath);
                            this.index = index;
                        }

                        @Override
                        protected Map<String, List<LazyTypeDescription.AnnotationToken>> getPathMap() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        /**
                         * Returns this collector's indexed path map.
                         *
                         * @return This collector's indexed path map.
                         */
                        protected abstract Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> getIndexedPathMap();

                        /**
                         * A base implementation for a collector for a type variable with two indices.
                         */
                        protected abstract static class DoubleIndexed extends WithIndex {

                            /**
                             * The type variable's first index.
                             */
                            private final int preIndex;

                            /**
                             * Creates a new annotation collector.
                             *
                             * @param descriptor The annotation descriptor.
                             * @param typePath   The type variable's type path.
                             * @param index      The type variable's index.
                             * @param preIndex   The type variable's first index.
                             */
                            protected DoubleIndexed(String descriptor, @MaybeNull TypePath typePath, int index, int preIndex) {
                                super(descriptor, typePath, index);
                                this.preIndex = preIndex;
                            }

                            @Override
                            protected Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> getIndexedPathMap() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            /**
                             * Returns this collector's double indexed path map.
                             *
                             * @return This collector's double indexed path map.
                             */
                            protected abstract Map<Integer, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>> getDoubleIndexedPathMap();
                        }
                    }
                }
            }

            /**
             * An annotation collector for a byte code element.
             */
            class ForByteCodeElement extends AbstractBase {

                /**
                 * The target collection.
                 */
                private final List<LazyTypeDescription.AnnotationToken> annotationTokens;

                /**
                 * Creates a new annotation collector for a byte code element.
                 *
                 * @param descriptor       The annotation descriptor.
                 * @param annotationTokens The target collection.
                 */
                protected ForByteCodeElement(String descriptor, List<LazyTypeDescription.AnnotationToken> annotationTokens) {
                    super(descriptor);
                    this.annotationTokens = annotationTokens;
                }

                @Override
                protected List<LazyTypeDescription.AnnotationToken> getTokens() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An annotation collector for a byte code element with an index.
                 */
                public static class WithIndex extends AbstractBase {

                    /**
                     * The byte code element's index.
                     */
                    private final int index;

                    /**
                     * The target collection.
                     */
                    private final Map<Integer, List<LazyTypeDescription.AnnotationToken>> annotationTokens;

                    /**
                     * Creates a new annotation collector for a byte code element with an index.
                     *
                     * @param descriptor       The annotation descriptor.
                     * @param index            The byte code element's index.
                     * @param annotationTokens The target collection.
                     */
                    protected WithIndex(String descriptor, int index, Map<Integer, List<LazyTypeDescription.AnnotationToken>> annotationTokens) {
                        super(descriptor);
                        this.index = index;
                        this.annotationTokens = annotationTokens;
                    }

                    @Override
                    protected List<LazyTypeDescription.AnnotationToken> getTokens() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * An annotation collector for a type variable.
             */
            class ForTypeVariable extends AbstractBase.ForTypeVariable {

                /**
                 * The target collection.
                 */
                private final Map<String, List<LazyTypeDescription.AnnotationToken>> pathMap;

                /**
                 * Creates a new annotation collector.
                 *
                 * @param descriptor The annotation descriptor.
                 * @param typePath   The type variable's type path.
                 * @param pathMap    The target collection.
                 */
                protected ForTypeVariable(String descriptor, @MaybeNull TypePath typePath, Map<String, List<LazyTypeDescription.AnnotationToken>> pathMap) {
                    super(descriptor, typePath);
                    this.pathMap = pathMap;
                }

                @Override
                protected Map<String, List<LazyTypeDescription.AnnotationToken>> getPathMap() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An annotation collector for a type variable with an index.
                 */
                public static class WithIndex extends AbstractBase.ForTypeVariable.WithIndex {

                    /**
                     * The target collection.
                     */
                    private final Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> indexedPathMap;

                    /**
                     * Creates a new annotation collector.
                     *
                     * @param descriptor     The annotation descriptor.
                     * @param typePath       The type variable's type path.
                     * @param index          The target index.
                     * @param indexedPathMap The target collection.
                     */
                    protected WithIndex(String descriptor, @MaybeNull TypePath typePath, int index, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> indexedPathMap) {
                        super(descriptor, typePath, index);
                        this.indexedPathMap = indexedPathMap;
                    }

                    @Override
                    protected Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> getIndexedPathMap() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * An annotation collector for a type variable with two indices.
                     */
                    public static class DoubleIndexed extends AbstractBase.ForTypeVariable.WithIndex.DoubleIndexed {

                        /**
                         * The target collection.
                         */
                        private final Map<Integer, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>> doubleIndexedPathMap;

                        /**
                         * Creates a new annotation collector.
                         *
                         * @param descriptor           The annotation descriptor.
                         * @param typePath             The type variable's type path.
                         * @param index                The target index.
                         * @param preIndex             The initial target index.
                         * @param doubleIndexedPathMap The target collection.
                         */
                        protected DoubleIndexed(String descriptor, @MaybeNull TypePath typePath, int index, int preIndex, Map<Integer, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>> doubleIndexedPathMap) {
                            super(descriptor, typePath, index, preIndex);
                            this.doubleIndexedPathMap = doubleIndexedPathMap;
                        }

                        @Override
                        protected Map<Integer, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>> getDoubleIndexedPathMap() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }
        }

        /**
         * A component type locator allows for the lazy location of an array's component type.
         */
        protected interface ComponentTypeLocator {

            /**
             * Binds this component type to a given property name of an annotation.
             *
             * @param name The name of an annotation property which the returned component type reference should
             *             query for resolving an array's component type.
             * @return A component type reference to an annotation value's component type.
             */
            ComponentTypeReference bind(String name);

            /**
             * A component type locator which cannot legally resolve an array's component type.
             */
            enum Illegal implements ComponentTypeLocator {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public ComponentTypeReference bind(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A component type locator that lazily analyses an annotation for resolving an annotation property's
             * array value's component type.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForAnnotationProperty implements ComponentTypeLocator {

                /**
                 * The type pool to query for type descriptions.
                 */
                private final TypePool typePool;

                /**
                 * The name of the annotation to analyze.
                 */
                private final String annotationName;

                /**
                 * Creates a new component type locator for an array value.
                 *
                 * @param typePool             The type pool to be used for looking up linked types.
                 * @param annotationDescriptor A descriptor of the annotation to analyze.
                 */
                public ForAnnotationProperty(TypePool typePool, String annotationDescriptor) {
                    this.typePool = typePool;
                    annotationName = annotationDescriptor.substring(1, annotationDescriptor.length() - 1).replace('/', '.');
                }

                public ComponentTypeReference bind(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A bound representation of a
                 * {@link net.bytebuddy.pool.TypePool.Default.ComponentTypeLocator.ForAnnotationProperty}.
                 */
                @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                protected class Bound implements ComponentTypeReference {

                    /**
                     * The name of the annotation property.
                     */
                    private final String name;

                    /**
                     * Creates a new bound component type locator for an annotation property.
                     *
                     * @param name The name of the annotation property.
                     */
                    protected Bound(String name) {
                        this.name = name;
                    }

                    @MaybeNull
                    public String resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A component type locator that locates an array type by a method's return value from its method descriptor.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForArrayType implements ComponentTypeLocator, ComponentTypeReference {

                /**
                 * The resolved component type's binary name.
                 */
                private final String componentType;

                /**
                 * Creates a new component type locator for an array type.
                 *
                 * @param methodDescriptor The method descriptor to resolve.
                 */
                public ForArrayType(String methodDescriptor) {
                    String arrayType = Type.getMethodType(methodDescriptor).getReturnType().getClassName();
                    componentType = arrayType.substring(0, arrayType.length() - 2);
                }

                public ComponentTypeReference bind(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A type registrant allows to register a generic type token.
         */
        protected interface GenericTypeRegistrant {

            /**
             * Registers a discovered generic type token.
             *
             * @param token The token to be registered.
             */
            void register(LazyTypeDescription.GenericTypeToken token);

            /**
             * A signature visitor that rejects any discovered generic type.
             */
            class RejectingSignatureVisitor extends SignatureVisitor {

                /**
                 * The message of the error message.
                 */
                private static final String MESSAGE = "Unexpected token in generic signature";

                /**
                 * Creates a new rejecting signature visitor.
                 */
                public RejectingSignatureVisitor() {
                    super(OpenedClassReader.ASM_API);
                }

                public void visitFormalTypeParameter(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitClassBound() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitInterfaceBound() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitSuperclass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitInterface() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitParameterType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitReturnType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitExceptionType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void visitBaseType(char descriptor) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void visitTypeVariable(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitArrayType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void visitClassType(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void visitInnerClassType(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void visitTypeArgument() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitTypeArgument(char wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void visitEnd() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A bag for collecting parameter meta information that is stored as debug information for implemented
         * methods.
         */
        protected static class ParameterBag {

            /**
             * An array of the method's parameter types.
             */
            private final Type[] parameterType;

            /**
             * A map containing the tokens that were collected until now.
             */
            private final Map<Integer, String> parameterRegistry;

            /**
             * Creates a new bag.
             *
             * @param parameterType An array of parameter types for the method on which this parameter bag
             *                      is used.
             */
            protected ParameterBag(Type[] parameterType) {
                this.parameterType = parameterType;
                parameterRegistry = new HashMap<Integer, String>();
            }

            protected void register(int offset, String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected List<LazyTypeDescription.MethodToken.ParameterToken> resolve(boolean isStatic) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A generic type extractor allows for an iterative extraction of generic type information.
         */
        protected static class GenericTypeExtractor extends GenericTypeRegistrant.RejectingSignatureVisitor implements GenericTypeRegistrant {

            /**
             * A registrant that receives any discovered type.
             */
            private final GenericTypeRegistrant genericTypeRegistrant;

            /**
             * The current token that is in the process of creation.
             */
            @UnknownNull
            private IncompleteToken incompleteToken;

            /**
             * Creates a new generic type extractor.
             *
             * @param genericTypeRegistrant The target to receive the complete type.
             */
            protected GenericTypeExtractor(GenericTypeRegistrant genericTypeRegistrant) {
                this.genericTypeRegistrant = genericTypeRegistrant;
            }

            public void visitBaseType(char descriptor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void visitTypeVariable(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public SignatureVisitor visitArrayType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void register(LazyTypeDescription.GenericTypeToken componentTypeToken) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void visitClassType(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void visitInnerClassType(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void visitTypeArgument() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public SignatureVisitor visitTypeArgument(char wildcard) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void visitEnd() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An incomplete {@link LazyTypeDescription.GenericTypeToken}.
             */
            protected interface IncompleteToken {

                /**
                 * Appends a lower bound to this token.
                 *
                 * @return A signature visitor for visiting the lower bound's type.
                 */
                SignatureVisitor appendLowerBound();

                /**
                 * Appends an upper bound to this token.
                 *
                 * @return A signature visitor for visiting the upper bound's type.
                 */
                SignatureVisitor appendUpperBound();

                /**
                 * Appends a direct bound to this token.
                 *
                 * @return A signature visitor for visiting the direct bound's type.
                 */
                SignatureVisitor appendDirectBound();

                /**
                 * Appends a placeholder to this token.
                 */
                void appendPlaceholder();

                /**
                 * Returns {@code true} if this token describes a type with parameters.
                 *
                 * @return {@code true} if this token describes a type with parameters.
                 */
                boolean isParameterized();

                /**
                 * Returns the name of this token.
                 *
                 * @return The name of this token.
                 */
                String getName();

                /**
                 * Converts this incomplete token to a completed token.
                 *
                 * @return The finalized token.
                 */
                LazyTypeDescription.GenericTypeToken toToken();

                /**
                 * An abstract base implementation of an incomplete token.
                 */
                abstract class AbstractBase implements IncompleteToken {

                    /**
                     * The parameters of this token.
                     */
                    protected final List<LazyTypeDescription.GenericTypeToken> parameters;

                    /**
                     * Creates a new base implementation of an incomplete token.
                     */
                    public AbstractBase() {
                        parameters = new ArrayList<LazyTypeDescription.GenericTypeToken>();
                    }

                    public SignatureVisitor appendDirectBound() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor appendUpperBound() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor appendLowerBound() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void appendPlaceholder() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A token for registering a direct bound.
                     */
                    protected class ForDirectBound implements GenericTypeRegistrant {

                        public void register(LazyTypeDescription.GenericTypeToken token) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A token for registering a wildcard with an upper bound.
                     */
                    protected class ForUpperBound implements GenericTypeRegistrant {

                        public void register(LazyTypeDescription.GenericTypeToken token) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A token for registering a wildcard with a lower bound.
                     */
                    protected class ForLowerBound implements GenericTypeRegistrant {

                        public void register(LazyTypeDescription.GenericTypeToken token) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * An incomplete token representing a generic type without an outer type.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForTopLevelType extends AbstractBase {

                    /**
                     * The internal name of the type.
                     */
                    private final String internalName;

                    /**
                     * Creates a new incomplete token representing a type without an outer type.
                     *
                     * @param internalName The internal name of the type.
                     */
                    public ForTopLevelType(String internalName) {
                        this.internalName = internalName;
                    }

                    public LazyTypeDescription.GenericTypeToken toToken() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isParameterized() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * An incomplete generic type token representing a type with an outer type.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForInnerClass extends AbstractBase {

                    /**
                     * The separator that indicates an inner type.
                     */
                    private static final char INNER_CLASS_SEPARATOR = '$';

                    /**
                     * The internal name of the type.
                     */
                    private final String internalName;

                    /**
                     * The token representing the outer type.
                     */
                    private final IncompleteToken outerTypeToken;

                    /**
                     * Creates a new incomplete token representing a type without an outer type.
                     *
                     * @param internalName   The internal name of the type.
                     * @param outerTypeToken The incomplete token representing the outer type.
                     */
                    public ForInnerClass(String internalName, IncompleteToken outerTypeToken) {
                        this.internalName = internalName;
                        this.outerTypeToken = outerTypeToken;
                    }

                    public LazyTypeDescription.GenericTypeToken toToken() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isParameterized() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A signature visitor for extracting a generic type resolution.
             *
             * @param <T> The type of the resolution this visitor extracts.
             */
            protected abstract static class ForSignature<T extends LazyTypeDescription.GenericTypeToken.Resolution> extends RejectingSignatureVisitor implements GenericTypeRegistrant {

                /**
                 * The resolved type variable tokens.
                 */
                protected final List<LazyTypeDescription.GenericTypeToken.OfFormalTypeVariable> typeVariableTokens;

                /**
                 * The name of the currently constructed type.
                 */
                @MaybeNull
                protected String currentTypeParameter;

                /**
                 * The bounds of the currently constructed type.
                 */
                @UnknownNull
                protected List<LazyTypeDescription.GenericTypeToken> currentBounds;

                /**
                 * Creates a new signature visitor.
                 */
                public ForSignature() {
                    typeVariableTokens = new ArrayList<LazyTypeDescription.GenericTypeToken.OfFormalTypeVariable>();
                }

                protected static <S extends LazyTypeDescription.GenericTypeToken.Resolution> S extract(String genericSignature, ForSignature<S> visitor) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void visitFormalTypeParameter(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitClassBound() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor visitInterfaceBound() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void register(LazyTypeDescription.GenericTypeToken token) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                protected void collectTypeParameter() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Completes the current resolution.
                 *
                 * @return The resolved generic signature.
                 */
                public abstract T resolve();

                /**
                 * A parser for a generic type signature.
                 */
                protected static class OfType extends ForSignature<LazyTypeDescription.GenericTypeToken.Resolution.ForType> {

                    /**
                     * The interface type's generic signatures.
                     */
                    private final List<LazyTypeDescription.GenericTypeToken> interfaceTypeTokens;

                    /**
                     * The super type's generic signature.
                     */
                    @UnknownNull
                    private LazyTypeDescription.GenericTypeToken superClassToken;

                    /**
                     * Creates a new parser for a type signature.
                     */
                    protected OfType() {
                        interfaceTypeTokens = new ArrayList<LazyTypeDescription.GenericTypeToken>();
                    }

                    public static LazyTypeDescription.GenericTypeToken.Resolution.ForType extract(@MaybeNull String genericSignature) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor visitSuperclass() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor visitInterface() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public LazyTypeDescription.GenericTypeToken.Resolution.ForType resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A registrant for the super type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                    protected class SuperClassRegistrant implements GenericTypeRegistrant {

                        public void register(LazyTypeDescription.GenericTypeToken token) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A registrant for the interface types.
                     */
                    @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                    protected class InterfaceTypeRegistrant implements GenericTypeRegistrant {

                        public void register(LazyTypeDescription.GenericTypeToken token) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A parser for a generic field signature.
                 */
                protected static class OfField implements GenericTypeRegistrant {

                    /**
                     * The generic field type.
                     */
                    @UnknownNull
                    private LazyTypeDescription.GenericTypeToken fieldTypeToken;

                    public static LazyTypeDescription.GenericTypeToken.Resolution.ForField extract(@MaybeNull String genericSignature) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void register(LazyTypeDescription.GenericTypeToken token) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    protected LazyTypeDescription.GenericTypeToken.Resolution.ForField resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A parser for a generic method signature.
                 */
                protected static class OfMethod extends ForSignature<LazyTypeDescription.GenericTypeToken.Resolution.ForMethod> {

                    /**
                     * The generic parameter types.
                     */
                    private final List<LazyTypeDescription.GenericTypeToken> parameterTypeTokens;

                    /**
                     * The generic exception types.
                     */
                    private final List<LazyTypeDescription.GenericTypeToken> exceptionTypeTokens;

                    /**
                     * The generic return type.
                     */
                    @UnknownNull
                    private LazyTypeDescription.GenericTypeToken returnTypeToken;

                    /**
                     * Creates a parser for a generic method signature.
                     */
                    public OfMethod() {
                        parameterTypeTokens = new ArrayList<LazyTypeDescription.GenericTypeToken>();
                        exceptionTypeTokens = new ArrayList<LazyTypeDescription.GenericTypeToken>();
                    }

                    public static LazyTypeDescription.GenericTypeToken.Resolution.ForMethod extract(@MaybeNull String genericSignature) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor visitParameterType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor visitReturnType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor visitExceptionType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public LazyTypeDescription.GenericTypeToken.Resolution.ForMethod resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A registrant for a parameter type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                    protected class ParameterTypeRegistrant implements GenericTypeRegistrant {

                        public void register(LazyTypeDescription.GenericTypeToken token) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A registrant for a return type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                    protected class ReturnTypeTypeRegistrant implements GenericTypeRegistrant {

                        public void register(LazyTypeDescription.GenericTypeToken token) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A registrant for an exception type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                    protected class ExceptionTypeRegistrant implements GenericTypeRegistrant {

                        public void register(LazyTypeDescription.GenericTypeToken token) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A parser for a generic field signature.
                 */
                protected static class OfRecordComponent implements GenericTypeRegistrant {

                    /**
                     * The generic field type.
                     */
                    @UnknownNull
                    private LazyTypeDescription.GenericTypeToken recordComponentType;

                    public static LazyTypeDescription.GenericTypeToken.Resolution.ForRecordComponent extract(@MaybeNull String genericSignature) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void register(LazyTypeDescription.GenericTypeToken token) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    protected LazyTypeDescription.GenericTypeToken.Resolution.ForRecordComponent resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }

        /**
         * A type description that looks up any referenced {@link net.bytebuddy.description.ByteCodeElement} or
         * {@link AnnotationDescription} by querying a type pool at lookup time.
         */
        protected static class LazyTypeDescription extends TypeDescription.AbstractBase.OfSimpleType {

            /**
             * Indicates that a type does not exist and does therefore not have a name.
             */
            @AlwaysNull
            private static final String NO_TYPE = null;

            /**
             * The type pool to be used for looking up linked types.
             */
            private final TypePool typePool;

            /**
             * The actual modifiers of this type.
             */
            private final int actualModifiers;

            /**
             * The modifiers of this type.
             */
            private final int modifiers;

            /**
             * The binary name of this type.
             */
            private final String name;

            /**
             * The type's super type's descriptor or {@code null} if this type does not define a super type.
             */
            @MaybeNull
            private final String superClassDescriptor;

            /**
             * The type's generic signature as found in the class file or {@code null} if the type is not generic.
             */
            @MaybeNull
            private final String genericSignature;

            /**
             * The resolution of this type's generic type.
             */
            private final GenericTypeToken.Resolution.ForType signatureResolution;

            /**
             * The descriptor of this type's interfaces.
             */
            private final List<String> interfaceTypeDescriptors;

            /**
             * A definition of this type's containment within another type or method.
             */
            private final TypeContainment typeContainment;

            /**
             * The binary name of this type's declaring type or {@code null} if no such type exists.
             */
            @MaybeNull
            private final String declaringTypeName;

            /**
             * A list of descriptors representing the types that are declared by this type.
             */
            private final List<String> declaredTypes;

            /**
             * {@code true} if this type is an anonymous type.
             */
            private final boolean anonymousType;

            /**
             * The binary name of the nest host or {@code null} if no nest host was specified.
             */
            @MaybeNull
            private final String nestHost;

            /**
             * A list of binary names of all specified nest members.
             */
            private final List<String> nestMembers;

            /**
             * A mapping of the super class's annotation tokens.
             */
            private final Map<String, List<AnnotationToken>> superClassAnnotationTokens;

            /**
             * A mapping of type annotations for this type's interface types by their indices.
             */
            private final Map<Integer, Map<String, List<AnnotationToken>>> interfaceAnnotationTokens;

            /**
             * A mapping of type annotations of the type variables' type annotations by their indices.
             */
            private final Map<Integer, Map<String, List<AnnotationToken>>> typeVariableAnnotationTokens;

            /**
             * A mapping of type annotations of the type variables' bounds' type annotations by their indices and each variable's index.
             */
            private final Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> typeVariableBoundsAnnotationTokens;

            /**
             * A list of tokens that represent the annotations of this type.
             */
            private final List<AnnotationToken> annotationTokens;

            /**
             * A token to represent module information or {@code null} if no module information is available.
             */
            @MaybeNull
            private final ModuleToken moduleToken;

            /**
             * A list of field tokens describing the field's of this type.
             */
            private final List<FieldToken> fieldTokens;

            /**
             * A list of method tokens describing the method's of this type.
             */
            private final List<MethodToken> methodTokens;

            /**
             * A list of record component tokens describing the record components of this type.
             */
            private final List<RecordComponentToken> recordComponentTokens;

            /**
             * A list of internal names of permitted subclasses.
             */
            private final List<String> permittedSubclasses;

            /**
             * The type's class file version.
             */
            private final ClassFileVersion classFileVersion;

            /**
             * Creates a new lazy type description.
             *
             * @param typePool                           The type pool to be used for looking up linked types.
             * @param actualModifiers                    The actual modifiers of this type.
             * @param modifiers                          The modifiers of this type.
             * @param name                               The binary name of this type.
             * @param superClassInternalName             The internal name of this type's super type or {@code null} if no such super type is defined.
             * @param interfaceInternalName              An array of this type's interfaces or {@code null} if this type does not define any interfaces.
             * @param genericSignature                   The type's generic signature as found in the class file or {@code null} if the type is not generic.
             * @param typeContainment                    A definition of this type's containment within another type or method.
             * @param declaringTypeInternalName          The internal name of this type's declaring type or {@code null} if no such type exists.
             * @param declaredTypes                      A list of descriptors representing the types that are declared by this type.
             * @param anonymousType                      {@code true} if this type is an anonymous type.
             * @param nestHostInternalName               The internal name of the nest host or {@code null} if no nest host was specified.
             * @param nestMemberInternalNames            A list of internal names of the nest members.
             * @param superClassAnnotationTokens         A mapping of the super class's annotation tokens.
             * @param interfaceAnnotationTokens          A mapping of type annotations for this type's interface types by their indices.
             * @param typeVariableAnnotationTokens       A mapping of type annotations of the type variables' type annotations by their indices.
             * @param typeVariableBoundsAnnotationTokens A mapping of type annotations of the type variables' bounds' type annotations by their indices
             *                                           and each variable's index.
             * @param annotationTokens                   A list of tokens that represent the annotations of this type.
             * @param moduleToken                        A token to represent module information or {@code null} if no module information is available.
             * @param fieldTokens                        A list of field tokens describing the field's of this type.
             * @param methodTokens                       A list of method tokens describing the method's of this type.
             * @param recordComponentTokens              A list of record component tokens describing the record components of this type.
             * @param permittedSubclasses                A list of internal names of permitted subclasses.
             * @param classFileVersion                   The type's class file version.
             */
            protected LazyTypeDescription(TypePool typePool, int actualModifiers, int modifiers, String name, @MaybeNull String superClassInternalName, @MaybeNull String[] interfaceInternalName, @MaybeNull String genericSignature, TypeContainment typeContainment, @MaybeNull String declaringTypeInternalName, List<String> declaredTypes, boolean anonymousType, @MaybeNull String nestHostInternalName, List<String> nestMemberInternalNames, Map<String, List<AnnotationToken>> superClassAnnotationTokens, Map<Integer, Map<String, List<AnnotationToken>>> interfaceAnnotationTokens, Map<Integer, Map<String, List<AnnotationToken>>> typeVariableAnnotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> typeVariableBoundsAnnotationTokens, List<AnnotationToken> annotationTokens, @MaybeNull ModuleToken moduleToken, List<FieldToken> fieldTokens, List<MethodToken> methodTokens, List<RecordComponentToken> recordComponentTokens, List<String> permittedSubclasses, ClassFileVersion classFileVersion) {
                this.typePool = typePool;
                this.actualModifiers = actualModifiers & ~Opcodes.ACC_SUPER;
                this.modifiers = modifiers & ~(Opcodes.ACC_SUPER | Opcodes.ACC_DEPRECATED);
                this.name = Type.getObjectType(name).getClassName();
                this.superClassDescriptor = superClassInternalName == null ? NO_TYPE : Type.getObjectType(superClassInternalName).getDescriptor();
                this.genericSignature = genericSignature;
                signatureResolution = RAW_TYPES ? GenericTypeToken.Resolution.Raw.INSTANCE : GenericTypeExtractor.ForSignature.OfType.extract(genericSignature);
                if (interfaceInternalName == null) {
                    interfaceTypeDescriptors = Collections.emptyList();
                } else {
                    interfaceTypeDescriptors = new ArrayList<String>(interfaceInternalName.length);
                    for (String internalName : interfaceInternalName) {
                        interfaceTypeDescriptors.add(Type.getObjectType(internalName).getDescriptor());
                    }
                }
                this.typeContainment = typeContainment;
                declaringTypeName = declaringTypeInternalName == null ? NO_TYPE : declaringTypeInternalName.replace('/', '.');
                this.declaredTypes = declaredTypes;
                this.anonymousType = anonymousType;
                nestHost = nestHostInternalName == null ? NO_TYPE : Type.getObjectType(nestHostInternalName).getClassName();
                nestMembers = new ArrayList<String>(nestMemberInternalNames.size());
                for (String nestMemberInternalName : nestMemberInternalNames) {
                    nestMembers.add(Type.getObjectType(nestMemberInternalName).getClassName());
                }
                this.superClassAnnotationTokens = superClassAnnotationTokens;
                this.interfaceAnnotationTokens = interfaceAnnotationTokens;
                this.typeVariableAnnotationTokens = typeVariableAnnotationTokens;
                this.typeVariableBoundsAnnotationTokens = typeVariableBoundsAnnotationTokens;
                this.annotationTokens = annotationTokens;
                this.moduleToken = moduleToken;
                this.fieldTokens = fieldTokens;
                this.methodTokens = methodTokens;
                this.recordComponentTokens = recordComponentTokens;
                this.permittedSubclasses = new ArrayList<String>(permittedSubclasses.size());
                for (String internalName : permittedSubclasses) {
                    this.permittedSubclasses.add(Type.getObjectType(internalName).getDescriptor());
                }
                this.classFileVersion = classFileVersion;
            }

            @MaybeNull
            public Generic getSuperClass() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getInterfaces() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public MethodDescription.InDefinedShape getEnclosingMethod() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public TypeDescription getEnclosingType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList getDeclaredTypes() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isAnonymousType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isLocalType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldList<FieldDescription.InDefinedShape> getDeclaredFields() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodList<MethodDescription.InDefinedShape> getDeclaredMethods() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public PackageDescription getPackage() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public ModuleDescription toModuleDescription() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public TypeDescription getDeclaringType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public int getModifiers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public int getActualModifiers(boolean superFlag) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription getNestHost() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList getNestMembers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AnnotationList getDeclaredAnnotations() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getTypeVariables() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public String getGenericSignature() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RecordComponentList<RecordComponentDescription.InDefinedShape> getRecordComponents() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRecord() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public boolean isSealed() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList getPermittedSubtypes() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public ClassFileVersion getClassFileVersion() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A list of field tokens representing each entry as a field description.
             */
            protected class FieldTokenList extends FieldList.AbstractBase<FieldDescription.InDefinedShape> {

                public FieldDescription.InDefinedShape get(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int size() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A list of method tokens representing each entry as a method description.
             */
            protected class MethodTokenList extends MethodList.AbstractBase<MethodDescription.InDefinedShape> {

                public MethodDescription.InDefinedShape get(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int size() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A list of record component tokens representing each record component as a description.
             */
            protected class RecordComponentTokenList extends RecordComponentList.AbstractBase<RecordComponentDescription.InDefinedShape> {

                public RecordComponentDescription.InDefinedShape get(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int size() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A declaration context encapsulates information about whether a type was declared within another type
             * or within a method of another type.
             */
            protected interface TypeContainment {

                /**
                 * Returns the enclosing method or {@code null} if no such method exists.
                 *
                 * @param typePool The type pool to be used for looking up linked types.
                 * @return A method description describing the linked type or {@code null}.
                 */
                @MaybeNull
                MethodDescription.InDefinedShape getEnclosingMethod(TypePool typePool);

                /**
                 * Returns the enclosing type or {@code null} if no such type exists.
                 *
                 * @param typePool The type pool to be used for looking up linked types.
                 * @return A type description describing the linked type or {@code null}.
                 */
                @MaybeNull
                TypeDescription getEnclosingType(TypePool typePool);

                /**
                 * Returns {@code true} if the type is self-contained.
                 *
                 * @return {@code true} if the type is self-contained.
                 */
                boolean isSelfContained();

                /**
                 * Returns {@code true} if the type is a local type unless it is an anonymous type.
                 *
                 * @return {@code true} if the type is a local type unless it is an anonymous type
                 */
                boolean isLocalType();

                /**
                 * Describes a type that is not contained within another type, a method or a constructor.
                 */
                enum SelfContained implements TypeContainment {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    @MaybeNull
                    public MethodDescription.InDefinedShape getEnclosingMethod(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @MaybeNull
                    public TypeDescription getEnclosingType(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isSelfContained() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isLocalType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * Describes a type that is contained within another type.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class WithinType implements TypeContainment {

                    /**
                     * The type's binary name.
                     */
                    private final String name;

                    /**
                     * {@code true} if the type is a local type unless it is an anonymous type.
                     */
                    private final boolean localType;

                    /**
                     * Creates a new type containment for a type that is declared within another type.
                     *
                     * @param internalName The type's internal name.
                     * @param localType    {@code true} if the type is a local type unless it is an anonymous type.
                     */
                    protected WithinType(String internalName, boolean localType) {
                        name = internalName.replace('/', '.');
                        this.localType = localType;
                    }

                    @MaybeNull
                    public MethodDescription.InDefinedShape getEnclosingMethod(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeDescription getEnclosingType(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isSelfContained() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isLocalType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * Describes a type that is contained within a method or constructor.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class WithinMethod implements TypeContainment {

                    /**
                     * The method's declaring type's internal name.
                     */
                    private final String name;

                    /**
                     * The method's internal name.
                     */
                    private final String methodName;

                    /**
                     * The method's descriptor.
                     */
                    private final String methodDescriptor;

                    /**
                     * Creates a new type containment for a type that is declared within a method.
                     *
                     * @param internalName     The method's declaring type's internal name.
                     * @param methodName       The method's internal name.
                     * @param methodDescriptor The method's descriptor.
                     */
                    protected WithinMethod(String internalName, String methodName, String methodDescriptor) {
                        name = internalName.replace('/', '.');
                        this.methodName = methodName;
                        this.methodDescriptor = methodDescriptor;
                    }

                    public MethodDescription.InDefinedShape getEnclosingMethod(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeDescription getEnclosingType(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isSelfContained() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isLocalType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A token that represents a generic Java type.
             */
            protected interface GenericTypeToken {

                /**
                 * Represents an empty type path.
                 */
                String EMPTY_TYPE_PATH = "";

                /**
                 * Represents a step to a component type within a type path.
                 */
                char COMPONENT_TYPE_PATH = '[';

                /**
                 * Represents a wildcard type step within a type path.
                 */
                char WILDCARD_TYPE_PATH = '*';

                /**
                 * Represents a (reversed) step to an inner class within a type path.
                 */
                char INNER_CLASS_PATH = '.';

                /**
                 * Represents an index type delimiter within a type path.
                 */
                char INDEXED_TYPE_DELIMITER = ';';

                /**
                 * Transforms this token into a generic type representation.
                 *
                 * @param typePool           The type pool to be used for locating non-generic type descriptions.
                 * @param typeVariableSource The type variable source.
                 * @param typePath           The type path of the resolved generic type.
                 * @param annotationTokens   A mapping of the type's annotation tokens by their type path.
                 * @return A description of the represented generic type.
                 */
                Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens);

                /**
                 * Determines if a generic type tokens represents a primary bound of a type variable. This method must only be invoked on types
                 * that represent a {@link Sort#NON_GENERIC},
                 * {@link Sort#PARAMETERIZED} or {@link Sort#VARIABLE}.
                 *
                 * @param typePool The type pool to use.
                 * @return {@code true} if this token represents a primary bound.
                 */
                boolean isPrimaryBound(TypePool typePool);

                /**
                 * Returns the type path prefix that needs to be appended to the existing type path before any further navigation on the parameterized
                 * type. This method must only be called on type tokens that represent parameterized type
                 *
                 * @return A type path segment that needs to be appended to the base type path before any further navigation on the parameterized type.
                 */
                String getTypePathPrefix();

                /**
                 * Represents a generic type token for a formal type variable.
                 */
                interface OfFormalTypeVariable {

                    /**
                     * Transforms this token into a generic type representation.
                     *
                     * @param typePool                 The type pool to be used for locating non-generic type descriptions.
                     * @param typeVariableSource       The type variable source.
                     * @param annotationTokens         A mapping of the type variables' type annotations.
                     * @param boundaryAnnotationTokens A mapping of the type variables' bounds' type annotation by their bound index.
                     * @return A generic type representation of this formal type variable.
                     */
                    Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, Map<String, List<AnnotationToken>> annotationTokens, Map<Integer, Map<String, List<AnnotationToken>>> boundaryAnnotationTokens);
                }

                /**
                 * A generic type token that represents a primitive type.
                 */
                enum ForPrimitiveType implements GenericTypeToken {

                    /**
                     * The generic type token describing the {@code boolean} type.
                     */
                    BOOLEAN(boolean.class),
                    /**
                     * The generic type token describing the {@code byte} type.
                     */
                    BYTE(byte.class),
                    /**
                     * The generic type token describing the {@code short} type.
                     */
                    SHORT(short.class),
                    /**
                     * The generic type token describing the {@code char} type.
                     */
                    CHAR(char.class),
                    /**
                     * The generic type token describing the {@code int} type.
                     */
                    INTEGER(int.class),
                    /**
                     * The generic type token describing the {@code long} type.
                     */
                    LONG(long.class),
                    /**
                     * The generic type token describing the {@code float} type.
                     */
                    FLOAT(float.class),
                    /**
                     * The generic type token describing the {@code double} type.
                     */
                    DOUBLE(double.class),
                    /**
                     * The generic type token describing the {@code void} type.
                     */
                    VOID(void.class);

                    /**
                     * A description of this primitive type token.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * Creates a new primitive type token.
                     *
                     * @param type The loaded type representing this primitive.
                     */
                    ForPrimitiveType(Class<?> type) {
                        typeDescription = ForLoadedType.of(type);
                    }

                    public static GenericTypeToken of(char descriptor) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isPrimaryBound(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getTypePathPrefix() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A representation of a lazy primitive type.
                     */
                    protected static class LazyPrimitiveType extends Generic.OfNonGenericType {

                        /**
                         * The type pool to use.
                         */
                        private final TypePool typePool;

                        /**
                         * This type's type path.
                         */
                        private final String typePath;

                        /**
                         * This type's type annotation tokens.
                         */
                        private final Map<String, List<AnnotationToken>> annotationTokens;

                        /**
                         * The represented type's description.
                         */
                        private final TypeDescription typeDescription;

                        /**
                         * Creates a new lazy primitive type.
                         *
                         * @param typePool         The type pool to use.
                         * @param typePath         This type's type path.
                         * @param annotationTokens This type's type annotation tokens.
                         * @param typeDescription  The represented type's description.
                         */
                        protected LazyPrimitiveType(TypePool typePool, String typePath, Map<String, List<AnnotationToken>> annotationTokens, TypeDescription typeDescription) {
                            this.typePool = typePool;
                            this.typePath = typePath;
                            this.annotationTokens = annotationTokens;
                            this.typeDescription = typeDescription;
                        }

                        public TypeDescription asErasure() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        @MaybeNull
                        public Generic getOwnerType() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        @MaybeNull
                        public Generic getComponentType() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A generic type token that represents an unbound wildcard.
                 */
                enum ForUnboundWildcard implements GenericTypeToken {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, @MaybeNull Map<String, List<AnnotationToken>> annotationTokens) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isPrimaryBound(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getTypePathPrefix() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A generic type representation of a generic unbound wildcard.
                     */
                    protected static class LazyUnboundWildcard extends Generic.OfWildcardType {

                        /**
                         * The type pool to use.
                         */
                        private final TypePool typePool;

                        /**
                         * This type's type path.
                         */
                        private final String typePath;

                        /**
                         * The type's type annotations.
                         */
                        private final Map<String, List<AnnotationToken>> annotationTokens;

                        /**
                         * Creates a new lazy unbound wildcard.
                         *
                         * @param typePool         The type pool to use.
                         * @param typePath         This type's type path.
                         * @param annotationTokens The type's type annotations.
                         */
                        protected LazyUnboundWildcard(TypePool typePool, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                            this.typePool = typePool;
                            this.typePath = typePath;
                            this.annotationTokens = annotationTokens;
                        }

                        public TypeList.Generic getUpperBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic getLowerBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A resolution of a type's, method's or field's generic types.
                 */
                interface Resolution {

                    /**
                     * Resolves the type variables of the represented element.
                     *
                     * @param typePool              The type pool to be used for locating non-generic type descriptions.
                     * @param typeVariableSource    The type variable source to use for resolving type variables.
                     * @param annotationTokens      A mapping of the type variables' type annotation tokens by their indices.
                     * @param boundAnnotationTokens A mapping of the type variables' bounds' type annotation tokens by their indices
                     *                              and each type variable's index.
                     * @return A list describing the resolved generic types.
                     */
                    TypeList.Generic resolveTypeVariables(TypePool typePool, TypeVariableSource typeVariableSource, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> boundAnnotationTokens);

                    /**
                     * A resolution of a type's, method's or field's generic types if all of the represented element's are raw.
                     */
                    enum Raw implements ForType, ForField, ForMethod, ForRecordComponent {

                        /**
                         * The singleton instance.
                         */
                        INSTANCE;

                        public Generic resolveSuperClass(String superClassDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, TypeDescription definingType) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic resolveInterfaceTypes(List<String> interfaceTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, TypeDescription definingType) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic resolveTypeVariables(TypePool typePool, TypeVariableSource typeVariableSource, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> boundAnnotationTokens) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Generic resolveFieldType(String fieldTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, FieldDescription.InDefinedShape definingField) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Generic resolveReturnType(String returnTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic resolveParameterTypes(List<String> parameterTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic resolveExceptionTypes(List<String> exceptionTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Generic resolveRecordType(String recordTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, RecordComponentDescription.InDefinedShape definingRecordComponent) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        /**
                         * Represents a non-generic type that defines type annotations.
                         */
                        protected static class RawAnnotatedType extends Generic.OfNonGenericType {

                            /**
                             * The type pool to use.
                             */
                            private final TypePool typePool;

                            /**
                             * The type's type path.
                             */
                            private final String typePath;

                            /**
                             * A mapping of this type's type annotations.
                             */
                            private final Map<String, List<AnnotationToken>> annotationTokens;

                            /**
                             * The represented non-generic type.
                             */
                            private final TypeDescription typeDescription;

                            /**
                             * Creates a new raw annotated type.
                             *
                             * @param typePool         The type pool to use.
                             * @param typePath         The type's type path.
                             * @param annotationTokens A mapping of this type's type annotations.
                             * @param typeDescription  The represented non-generic type.
                             */
                            protected RawAnnotatedType(TypePool typePool, String typePath, Map<String, List<AnnotationToken>> annotationTokens, TypeDescription typeDescription) {
                                this.typePool = typePool;
                                this.typePath = typePath;
                                this.annotationTokens = annotationTokens;
                                this.typeDescription = typeDescription;
                            }

                            protected static Generic of(TypePool typePool, @MaybeNull Map<String, List<AnnotationToken>> annotationTokens, String descriptor) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeDescription asErasure() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            @MaybeNull
                            public Generic getOwnerType() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            @MaybeNull
                            public Generic getComponentType() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public AnnotationList getDeclaredAnnotations() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            /**
                             * A generic type list representing raw types.
                             */
                            protected static class LazyRawAnnotatedTypeList extends TypeList.Generic.AbstractBase {

                                /**
                                 * The type pool to use for locating types.
                                 */
                                private final TypePool typePool;

                                /**
                                 * A mapping of the represented types' type annotation tokens by their indices.
                                 */
                                private final Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens;

                                /**
                                 * A list of type descriptors that this list represents.
                                 */
                                private final List<String> descriptors;

                                /**
                                 * Creates a generic type list only representing raw types.
                                 *
                                 * @param typePool         The type pool to use for locating types.
                                 * @param annotationTokens A mapping of the represented types' type annotation tokens by their indices.
                                 * @param descriptors      A list of type descriptors that this list represents.
                                 */
                                protected LazyRawAnnotatedTypeList(TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, List<String> descriptors) {
                                    this.typePool = typePool;
                                    this.annotationTokens = annotationTokens;
                                    this.descriptors = descriptors;
                                }

                                protected static TypeList.Generic of(TypePool typePool, @MaybeNull Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, List<String> descriptors) {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }

                                public Generic get(int index) {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }

                                public int size() {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }

                                public TypeList asErasures() {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }

                                public TypeList.Generic asRawTypes() {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }

                                public int getStackSize() {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }
                            }
                        }
                    }

                    /**
                     * A resolution of a type's, method's or field's generic types if its generic signature is malformed.
                     */
                    enum Malformed implements ForType, ForField, ForMethod, ForRecordComponent {

                        /**
                         * The singleton instance.
                         */
                        INSTANCE;

                        public Generic resolveSuperClass(String superClassDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, TypeDescription definingType) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic resolveInterfaceTypes(List<String> interfaceTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, TypeDescription definingType) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic resolveTypeVariables(TypePool typePool, TypeVariableSource typeVariableSource, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> boundAnnotationTokens) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Generic resolveFieldType(String fieldTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, FieldDescription.InDefinedShape definingField) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Generic resolveReturnType(String returnTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic resolveParameterTypes(List<String> parameterTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic resolveExceptionTypes(List<String> exceptionTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Generic resolveRecordType(String recordTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, RecordComponentDescription.InDefinedShape definingRecordComponent) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A resolution of the generic types of a {@link TypeDescription}.
                     */
                    interface ForType extends Resolution {

                        /**
                         * Resolves the generic super type of the represented type.
                         *
                         * @param superClassDescriptor The descriptor of the raw super type.
                         * @param typePool             The type pool to be used for locating non-generic type descriptions.
                         * @param annotationTokens     A mapping of the super type's type annotation tokens.
                         * @param definingType         The type that defines this super type.
                         * @return A description of this type's generic super type.
                         */
                        Generic resolveSuperClass(String superClassDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, TypeDescription definingType);

                        /**
                         * Resolves the generic interface types of the represented type.
                         *
                         * @param interfaceTypeDescriptors The descriptor of the raw interface types.
                         * @param typePool                 The type pool to be used for locating non-generic type descriptions.
                         * @param annotationTokens         A mapping of the interface types' type annotation tokens by their indices.
                         * @param definingType             The type that defines these interface type.
                         * @return A description of this type's generic interface types.
                         */
                        TypeList.Generic resolveInterfaceTypes(List<String> interfaceTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, TypeDescription definingType);

                        /**
                         * An implementation of a tokenized resolution of generic types of a {@link TypeDescription}.
                         */
                        @HashCodeAndEqualsPlugin.Enhance
                        class Tokenized implements ForType {

                            /**
                             * The super type's generic type token.
                             */
                            private final GenericTypeToken superClassToken;

                            /**
                             * The interface type's generic type tokens.
                             */
                            private final List<GenericTypeToken> interfaceTypeTokens;

                            /**
                             * The type variables generic type tokens.
                             */
                            private final List<OfFormalTypeVariable> typeVariableTokens;

                            /**
                             * Creates a new tokenized resolution of a {@link TypeDescription}'s generic signatures.
                             *
                             * @param superClassToken     The super class's generic type token.
                             * @param interfaceTypeTokens The interface type's generic type tokens.
                             * @param typeVariableTokens  The type variables generic type tokens.
                             */
                            protected Tokenized(GenericTypeToken superClassToken, List<GenericTypeToken> interfaceTypeTokens, List<OfFormalTypeVariable> typeVariableTokens) {
                                this.superClassToken = superClassToken;
                                this.interfaceTypeTokens = interfaceTypeTokens;
                                this.typeVariableTokens = typeVariableTokens;
                            }

                            public Generic resolveSuperClass(String superClassDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, TypeDescription definingType) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeList.Generic resolveInterfaceTypes(List<String> interfaceTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, TypeDescription definingType) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeList.Generic resolveTypeVariables(TypePool typePool, TypeVariableSource typeVariableSource, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> boundAnnotationTokens) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }
                        }
                    }

                    /**
                     * A resolution of the generic type of a {@link FieldDescription}.
                     */
                    interface ForField {

                        /**
                         * Resolves the field type of the represented field.
                         *
                         * @param fieldTypeDescriptor The descriptor of the raw field type.
                         * @param typePool            The type pool to be used for locating non-generic type descriptions.
                         * @param annotationTokens    A mapping of the represented types' type annotation tokens.
                         * @param definingField       The field that defines this type.
                         * @return A generic type representation of the field's type.
                         */
                        Generic resolveFieldType(String fieldTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, FieldDescription.InDefinedShape definingField);

                        /**
                         * An implementation of a tokenized resolution of the generic type of a {@link FieldDescription}.
                         */
                        @HashCodeAndEqualsPlugin.Enhance
                        class Tokenized implements ForField {

                            /**
                             * The token of the represented field's type.
                             */
                            private final GenericTypeToken fieldTypeToken;

                            /**
                             * Creates a new tokenized resolution of a {@link FieldDescription}'s type.
                             *
                             * @param fieldTypeToken The token of the represented field's type.
                             */
                            protected Tokenized(GenericTypeToken fieldTypeToken) {
                                this.fieldTypeToken = fieldTypeToken;
                            }

                            public Generic resolveFieldType(String fieldTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, FieldDescription.InDefinedShape definingField) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }
                        }
                    }

                    /**
                     * A resolution of the generic types of a {@link MethodDescription}.
                     */
                    interface ForMethod extends Resolution {

                        /**
                         * Resolves the return type of the represented method.
                         *
                         * @param returnTypeDescriptor The descriptor of the raw return type.
                         * @param typePool             The type pool to be used for locating non-generic type descriptions.
                         * @param annotationTokens     A mapping of the return type's type annotation tokens.
                         * @param definingMethod       The method that defines this return type.
                         * @return A description of this type's generic return type.
                         */
                        Generic resolveReturnType(String returnTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, MethodDescription.InDefinedShape definingMethod);

                        /**
                         * Resolves the generic parameter types of the represented method.
                         *
                         * @param parameterTypeDescriptors The descriptor of the raw parameter types.
                         * @param typePool                 The type pool to be used for locating non-generic type descriptions.
                         * @param annotationTokens         A mapping of the parameter types' type annotation tokens by their indices.
                         * @param definingMethod           The method that defines these parameter types.
                         * @return A description of this type's generic interface types.
                         */
                        TypeList.Generic resolveParameterTypes(List<String> parameterTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, MethodDescription.InDefinedShape definingMethod);

                        /**
                         * Resolves the generic parameter types of the represented method.
                         *
                         * @param exceptionTypeDescriptors The descriptor of the raw exception types.
                         * @param typePool                 The type pool to be used for locating non-generic type descriptions.
                         * @param annotationTokens         A mapping of the exception types' type annotation tokens by their indices.
                         * @param definingMethod           The method that defines these exception types.
                         * @return A description of this type's generic interface types.
                         */
                        TypeList.Generic resolveExceptionTypes(List<String> exceptionTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, MethodDescription.InDefinedShape definingMethod);

                        /**
                         * An implementation of a tokenized resolution of generic types of a {@link MethodDescription}.
                         */
                        @HashCodeAndEqualsPlugin.Enhance
                        class Tokenized implements ForMethod {

                            /**
                             * A token describing the represented method's return type.
                             */
                            private final GenericTypeToken returnTypeToken;

                            /**
                             * A token describing the represented method's parameter types.
                             */
                            private final List<GenericTypeToken> parameterTypeTokens;

                            /**
                             * A token describing the represented method's exception types.
                             */
                            private final List<GenericTypeToken> exceptionTypeTokens;

                            /**
                             * A token describing the represented method's type variables.
                             */
                            private final List<OfFormalTypeVariable> typeVariableTokens;

                            /**
                             * Creates a new tokenized resolution of a {@link MethodDescription}'s generic signatures.
                             *
                             * @param returnTypeToken     A token describing the represented method's return type.
                             * @param parameterTypeTokens A token describing the represented method's parameter types.
                             * @param exceptionTypeTokens A token describing the represented method's exception types.
                             * @param typeVariableTokens  A token describing the represented method's type variables.
                             */
                            protected Tokenized(GenericTypeToken returnTypeToken, List<GenericTypeToken> parameterTypeTokens, List<GenericTypeToken> exceptionTypeTokens, List<OfFormalTypeVariable> typeVariableTokens) {
                                this.returnTypeToken = returnTypeToken;
                                this.parameterTypeTokens = parameterTypeTokens;
                                this.exceptionTypeTokens = exceptionTypeTokens;
                                this.typeVariableTokens = typeVariableTokens;
                            }

                            public Generic resolveReturnType(String returnTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeList.Generic resolveParameterTypes(List<String> parameterTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeList.Generic resolveExceptionTypes(List<String> exceptionTypeDescriptors, TypePool typePool, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, MethodDescription.InDefinedShape definingMethod) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeList.Generic resolveTypeVariables(TypePool typePool, TypeVariableSource typeVariableSource, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> boundAnnotationTokens) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }
                        }
                    }

                    /**
                     * A resolution of the generic type of a {@link RecordComponentDescription}.
                     */
                    interface ForRecordComponent {

                        /**
                         * Resolves a record component's type.
                         *
                         * @param recordTypeDescriptor    The record component's descriptor.
                         * @param typePool                The type pool to be used for locating non-generic type descriptions.
                         * @param annotationTokens        A mapping of the represented types' type annotation tokens.
                         * @param definingRecordComponent The defining record component.
                         * @return A generic type representation of the record component's type.
                         */
                        Generic resolveRecordType(String recordTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, RecordComponentDescription.InDefinedShape definingRecordComponent);

                        /**
                         * An implementation of a tokenized resolution of the generic type of a {@link RecordComponentDescription}.
                         */
                        @HashCodeAndEqualsPlugin.Enhance
                        class Tokenized implements ForRecordComponent {

                            /**
                             * The token of the represented record component's type.
                             */
                            private final GenericTypeToken recordComponentTypeToken;

                            /**
                             * Creates a new tokenized resolution of a {@link RecordComponentDescription}'s type.
                             *
                             * @param recordComponentTypeToken The token of the represented record component's type.
                             */
                            protected Tokenized(GenericTypeToken recordComponentTypeToken) {
                                this.recordComponentTypeToken = recordComponentTypeToken;
                            }

                            public Generic resolveRecordType(String recordTypeDescriptor, TypePool typePool, Map<String, List<AnnotationToken>> annotationTokens, RecordComponentDescription.InDefinedShape definingRecordComponent) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }
                        }
                    }
                }

                /**
                 * A generic type token that represents a non-generic type.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForRawType implements GenericTypeToken {

                    /**
                     * The name of the represented type.
                     */
                    private final String name;

                    /**
                     * Creates a new type token that represents a non-generic type.
                     *
                     * @param name The name of the represented type.
                     */
                    protected ForRawType(String name) {
                        this.name = name;
                    }

                    public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isPrimaryBound(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getTypePathPrefix() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A generic type token that represents a type variable.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForTypeVariable implements GenericTypeToken {

                    /**
                     * This type variable's nominal symbol.
                     */
                    private final String symbol;

                    /**
                     * Creates a generic type token that represents a type variable.
                     *
                     * @param symbol This type variable's nominal symbol.
                     */
                    protected ForTypeVariable(String symbol) {
                        this.symbol = symbol;
                    }

                    public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isPrimaryBound(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getTypePathPrefix() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * An annotated representation of a formal type variable.
                     */
                    protected static class AnnotatedTypeVariable extends Generic.OfTypeVariable {

                        /**
                         * The type pool to use.
                         */
                        private final TypePool typePool;

                        /**
                         * The represented annotation tokens.
                         */
                        private final List<AnnotationToken> annotationTokens;

                        /**
                         * The represented type variable.
                         */
                        private final Generic typeVariable;

                        /**
                         * Creates a new annotated type variable.
                         *
                         * @param typePool         The type pool to use.
                         * @param annotationTokens The represented annotation tokens.
                         * @param typeVariable     The represented type variable.
                         */
                        protected AnnotatedTypeVariable(TypePool typePool, List<AnnotationToken> annotationTokens, Generic typeVariable) {
                            this.typePool = typePool;
                            this.annotationTokens = annotationTokens;
                            this.typeVariable = typeVariable;
                        }

                        public TypeList.Generic getUpperBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeVariableSource getTypeVariableSource() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public String getSymbol() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * Represents a type variable that a type references but that does not exist. Such type variables are only emitted by wrongful
                     * compilation either due to the isolated recompilation of outer classes or due to bugs in compilers.
                     */
                    protected static class UnresolvedTypeVariable extends Generic.OfTypeVariable {

                        /**
                         * The undeclared type variable's source.
                         */
                        private final TypeVariableSource typeVariableSource;

                        /**
                         * The type pool to use.
                         */
                        private final TypePool typePool;

                        /**
                         * The type variable's symbol.
                         */
                        private final String symbol;

                        /**
                         * The type variable's annotation tokens.
                         */
                        private final List<AnnotationToken> annotationTokens;

                        /**
                         * Creates an unresolved type variable.
                         *
                         * @param typeVariableSource The undeclared type variable's source.
                         * @param typePool           The type pool to use.
                         * @param symbol             The type variable's symbol.
                         * @param annotationTokens   The type variable's annotation tokens.
                         */
                        protected UnresolvedTypeVariable(TypeVariableSource typeVariableSource, TypePool typePool, String symbol, List<AnnotationToken> annotationTokens) {
                            this.typeVariableSource = typeVariableSource;
                            this.typePool = typePool;
                            this.symbol = symbol;
                            this.annotationTokens = annotationTokens;
                        }

                        public TypeList.Generic getUpperBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeVariableSource getTypeVariableSource() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public String getSymbol() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A generic type token that represent a formal type variable, i.e. a type variable including its upper bounds.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    protected static class Formal implements GenericTypeToken.OfFormalTypeVariable {

                        /**
                         * This type variable's nominal symbol.
                         */
                        private final String symbol;

                        /**
                         * A list of tokens that represent this type variable's upper bounds.
                         */
                        private final List<GenericTypeToken> boundTypeTokens;

                        /**
                         * Creates generic type token that represent a formal type variable.
                         *
                         * @param symbol          This type variable's nominal symbol.
                         * @param boundTypeTokens A list of tokens that represent this type variable's upper bounds.
                         */
                        protected Formal(String symbol, List<GenericTypeToken> boundTypeTokens) {
                            this.symbol = symbol;
                            this.boundTypeTokens = boundTypeTokens;
                        }

                        public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, @MaybeNull Map<String, List<AnnotationToken>> annotationTokens, @MaybeNull Map<Integer, Map<String, List<AnnotationToken>>> boundaryAnnotationTokens) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        /**
                         * A type description that represents a type variable with bounds that are resolved lazily.
                         */
                        protected static class LazyTypeVariable extends Generic.OfTypeVariable {

                            /**
                             * The type pool to use for locating type descriptions.
                             */
                            private final TypePool typePool;

                            /**
                             * The type variable source to use for locating type variables.
                             */
                            private final TypeVariableSource typeVariableSource;

                            /**
                             * The type variable's type annotation tokens.
                             */
                            private final Map<String, List<AnnotationToken>> annotationTokens;

                            /**
                             * A mapping of the type variable bounds' type annotation tokens by their indices.
                             */
                            private final Map<Integer, Map<String, List<AnnotationToken>>> boundaryAnnotationTokens;

                            /**
                             * The type variable's symbol.
                             */
                            private final String symbol;

                            /**
                             * Tokenized representations of the type variables bound types.
                             */
                            private final List<GenericTypeToken> boundTypeTokens;

                            /**
                             * Creates a lazy type description of a type variables.
                             *
                             * @param typePool                 The type pool to use for locating type descriptions.
                             * @param typeVariableSource       The type variable source to use for locating type variables.
                             * @param annotationTokens         The type variable's type annotation tokens.
                             * @param boundaryAnnotationTokens A mapping of the type variable bounds' type annotation tokens by their indices.
                             * @param symbol                   The type variable's symbol.
                             * @param boundTypeTokens          Tokenized representations of the type variables bound types.
                             */
                            protected LazyTypeVariable(TypePool typePool, TypeVariableSource typeVariableSource, Map<String, List<AnnotationToken>> annotationTokens, Map<Integer, Map<String, List<AnnotationToken>>> boundaryAnnotationTokens, String symbol, List<GenericTypeToken> boundTypeTokens) {
                                this.typePool = typePool;
                                this.typeVariableSource = typeVariableSource;
                                this.annotationTokens = annotationTokens;
                                this.boundaryAnnotationTokens = boundaryAnnotationTokens;
                                this.symbol = symbol;
                                this.boundTypeTokens = boundTypeTokens;
                            }

                            public TypeList.Generic getUpperBounds() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeVariableSource getTypeVariableSource() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public String getSymbol() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public AnnotationList getDeclaredAnnotations() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            /**
                             * A list representing a formal type variable's bounds.
                             */
                            protected static class LazyBoundTokenList extends TypeList.Generic.AbstractBase {

                                /**
                                 * The type pool to use.
                                 */
                                private final TypePool typePool;

                                /**
                                 * The type variable source for locating type variables.
                                 */
                                private final TypeVariableSource typeVariableSource;

                                /**
                                 * A mapping of the bound type's type annotations by their bound index.
                                 */
                                private final Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens;

                                /**
                                 * The bound types in their tokenized form.
                                 */
                                private final List<GenericTypeToken> boundTypeTokens;

                                /**
                                 * Creates a new lazy bound token list for a type variable.
                                 *
                                 * @param typePool           The type pool to use.
                                 * @param typeVariableSource The type variable source for locating type variables.
                                 * @param annotationTokens   A mapping of the bound type's type annotations by their bound index.
                                 * @param boundTypeTokens    The bound types in their tokenized form.
                                 */
                                protected LazyBoundTokenList(TypePool typePool, TypeVariableSource typeVariableSource, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, List<GenericTypeToken> boundTypeTokens) {
                                    this.typePool = typePool;
                                    this.typeVariableSource = typeVariableSource;
                                    this.annotationTokens = annotationTokens;
                                    this.boundTypeTokens = boundTypeTokens;
                                }

                                public Generic get(int index) {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }

                                public int size() {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }
                            }
                        }
                    }
                }

                /**
                 * A generic type token that represents a generic array.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForGenericArray implements GenericTypeToken {

                    /**
                     * The array's component type.
                     */
                    private final GenericTypeToken componentTypeToken;

                    /**
                     * Creates a generic type token that represents a generic array.
                     *
                     * @param componentTypeToken The array's component type.
                     */
                    protected ForGenericArray(GenericTypeToken componentTypeToken) {
                        this.componentTypeToken = componentTypeToken;
                    }

                    public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isPrimaryBound(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getTypePathPrefix() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A generic type representation of a generic array.
                     */
                    protected static class LazyGenericArray extends Generic.OfGenericArray {

                        /**
                         * The type pool to use.
                         */
                        private final TypePool typePool;

                        /**
                         * The type variable source for locating type variables.
                         */
                        private final TypeVariableSource typeVariableSource;

                        /**
                         * This type's type path.
                         */
                        private final String typePath;

                        /**
                         * This type's type annotations.
                         */
                        private final Map<String, List<AnnotationToken>> annotationTokens;

                        /**
                         * A tokenized representation of this generic arrays's component type.
                         */
                        private final GenericTypeToken componentTypeToken;

                        /**
                         * Creates a new lazy generic array.
                         *
                         * @param typePool           The type pool to use.
                         * @param typeVariableSource The type variable source for locating type variables.
                         * @param typePath           This type's type path.
                         * @param annotationTokens   This type's type annotations.
                         * @param componentTypeToken A tokenized representation of this generic arrays's component type.
                         */
                        protected LazyGenericArray(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens, GenericTypeToken componentTypeToken) {
                            this.typePool = typePool;
                            this.typeVariableSource = typeVariableSource;
                            this.typePath = typePath;
                            this.annotationTokens = annotationTokens;
                            this.componentTypeToken = componentTypeToken;
                        }

                        public Generic getComponentType() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A generic type token for a wildcard that is bound below.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForLowerBoundWildcard implements GenericTypeToken {

                    /**
                     * A token that represents the wildcard's lower bound.
                     */
                    private final GenericTypeToken boundTypeToken;

                    /**
                     * Creates a generic type token for a wildcard that is bound below.
                     *
                     * @param boundTypeToken A token that represents the wildcard's lower bound.
                     */
                    protected ForLowerBoundWildcard(GenericTypeToken boundTypeToken) {
                        this.boundTypeToken = boundTypeToken;
                    }

                    public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isPrimaryBound(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getTypePathPrefix() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A generic type representation of a lower bound wildcard.
                     */
                    protected static class LazyLowerBoundWildcard extends Generic.OfWildcardType {

                        /**
                         * The type pool to use.
                         */
                        private final TypePool typePool;

                        /**
                         * The type variable source for locating type variables.
                         */
                        private final TypeVariableSource typeVariableSource;

                        /**
                         * This type's type path.
                         */
                        private final String typePath;

                        /**
                         * This type's type annotations.
                         */
                        private final Map<String, List<AnnotationToken>> annotationTokens;

                        /**
                         * A tokenized representation of this wildcard's bound.
                         */
                        private final GenericTypeToken boundTypeToken;

                        /**
                         * Creates a new lazy lower bound wildcard.
                         *
                         * @param typePool           The type pool to use.
                         * @param typeVariableSource The type variable source for locating type variables.
                         * @param typePath           This type's type path.
                         * @param annotationTokens   This type's type annotations.
                         * @param boundTypeToken     A tokenized representation of this wildcard's bound.
                         */
                        protected LazyLowerBoundWildcard(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens, GenericTypeToken boundTypeToken) {
                            this.typePool = typePool;
                            this.typeVariableSource = typeVariableSource;
                            this.typePath = typePath;
                            this.annotationTokens = annotationTokens;
                            this.boundTypeToken = boundTypeToken;
                        }

                        public TypeList.Generic getUpperBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic getLowerBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A generic type token for a wildcard that is bound above.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForUpperBoundWildcard implements GenericTypeToken {

                    /**
                     * A token that represents the wildcard's upper bound.
                     */
                    private final GenericTypeToken boundTypeToken;

                    /**
                     * Creates a generic type token for a wildcard that is bound above.
                     *
                     * @param boundTypeToken A token that represents the wildcard's upper bound.
                     */
                    protected ForUpperBoundWildcard(GenericTypeToken boundTypeToken) {
                        this.boundTypeToken = boundTypeToken;
                    }

                    public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isPrimaryBound(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getTypePathPrefix() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A generic type representation of a tokenized wildcard with an upper bound.
                     */
                    protected static class LazyUpperBoundWildcard extends Generic.OfWildcardType {

                        /**
                         * The type pool to use.
                         */
                        private final TypePool typePool;

                        /**
                         * The type variable source for locating type variables.
                         */
                        private final TypeVariableSource typeVariableSource;

                        /**
                         * This type's type path.
                         */
                        private final String typePath;

                        /**
                         * This type's type annotations.
                         */
                        private final Map<String, List<AnnotationToken>> annotationTokens;

                        /**
                         * A tokenized representation of this wildcard's bound.
                         */
                        private final GenericTypeToken boundTypeToken;

                        /**
                         * Creates a new lazy upper bound wildcard.
                         *
                         * @param typePool           The type pool to use.
                         * @param typeVariableSource The type variable source for locating type variables.
                         * @param typePath           This type's type path.
                         * @param annotationTokens   This type's type annotations.
                         * @param boundTypeToken     A tokenized representation of this wildcard's bound.
                         */
                        protected LazyUpperBoundWildcard(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens, GenericTypeToken boundTypeToken) {
                            this.typePool = typePool;
                            this.typeVariableSource = typeVariableSource;
                            this.typePath = typePath;
                            this.annotationTokens = annotationTokens;
                            this.boundTypeToken = boundTypeToken;
                        }

                        public TypeList.Generic getUpperBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic getLowerBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A generic type token that represents a parameterized type.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                class ForParameterizedType implements GenericTypeToken {

                    /**
                     * The name of the parameterized type's erasure.
                     */
                    private final String name;

                    /**
                     * A list of tokens that represent the parameters of the represented type.
                     */
                    private final List<GenericTypeToken> parameterTypeTokens;

                    /**
                     * Creates a type token that represents a parameterized type.
                     *
                     * @param name                The name of the parameterized type's erasure.
                     * @param parameterTypeTokens A list of tokens that represent the parameters of the represented type.
                     */
                    protected ForParameterizedType(String name, List<GenericTypeToken> parameterTypeTokens) {
                        this.name = name;
                        this.parameterTypeTokens = parameterTypeTokens;
                    }

                    public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isPrimaryBound(TypePool typePool) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getTypePathPrefix() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A generic type token to describe a parameterized type description with a generic owner type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    public static class Nested implements GenericTypeToken {

                        /**
                         * The name of the parameterized type's erasure.
                         */
                        private final String name;

                        /**
                         * A list of tokens that represent the parameters of the represented type.
                         */
                        private final List<GenericTypeToken> parameterTypeTokens;

                        /**
                         * A token that describes the described parameterized type's owner type.
                         */
                        private final GenericTypeToken ownerTypeToken;

                        /**
                         * Creates a type token that represents a parameterized type.
                         *
                         * @param name                The name of the parameterized type's erasure.
                         * @param parameterTypeTokens A list of tokens that represent the parameters of the represented type.
                         * @param ownerTypeToken      A token that describes the described parameterized type's owner type.
                         */
                        protected Nested(String name, List<GenericTypeToken> parameterTypeTokens, GenericTypeToken ownerTypeToken) {
                            this.name = name;
                            this.parameterTypeTokens = parameterTypeTokens;
                            this.ownerTypeToken = ownerTypeToken;
                        }

                        public Generic toGenericType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public String getTypePathPrefix() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public boolean isPrimaryBound(TypePool typePool) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        /**
                         * A lazy description of a parameterized type with an owner type.
                         */
                        protected static class LazyParameterizedType extends Generic.OfParameterizedType {

                            /**
                             * The type pool that is used for locating a generic type.
                             */
                            private final TypePool typePool;

                            /**
                             * The type variable source to use for resolving type variables.
                             */
                            private final TypeVariableSource typeVariableSource;

                            /**
                             * This type's type path.
                             */
                            private final String typePath;

                            /**
                             * A mapping of type annotations for this type.
                             */
                            private final Map<String, List<AnnotationToken>> annotationTokens;

                            /**
                             * The binary name of this parameterized type's raw type.
                             */
                            private final String name;

                            /**
                             * Tokens that represent this parameterized type's parameters.
                             */
                            private final List<GenericTypeToken> parameterTypeTokens;

                            /**
                             * A token that represents this type's owner type.
                             */
                            private final GenericTypeToken ownerTypeToken;

                            /**
                             * Creates a new lazy parameterized type.
                             *
                             * @param typePool            The type pool that is used for locating a generic type.
                             * @param typeVariableSource  The type variable source to use for resolving type variables.
                             * @param typePath            This type's type path.
                             * @param annotationTokens    A mapping of type annotations for this type.
                             * @param name                The binary name of this parameterized type's raw type.
                             * @param parameterTypeTokens Tokens that represent this parameterized type's parameters.
                             * @param ownerTypeToken      A token that represents this type's owner type.
                             */
                            protected LazyParameterizedType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens, String name, List<GenericTypeToken> parameterTypeTokens, GenericTypeToken ownerTypeToken) {
                                this.typePool = typePool;
                                this.typeVariableSource = typeVariableSource;
                                this.typePath = typePath;
                                this.annotationTokens = annotationTokens;
                                this.name = name;
                                this.parameterTypeTokens = parameterTypeTokens;
                                this.ownerTypeToken = ownerTypeToken;
                            }

                            public TypeDescription asErasure() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeList.Generic getTypeArguments() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            @MaybeNull
                            public Generic getOwnerType() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public AnnotationList getDeclaredAnnotations() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }
                        }
                    }

                    /**
                     * A generic type description that represents a parameterized type <b>without</b> an enclosing generic owner type.
                     */
                    protected static class LazyParameterizedType extends Generic.OfParameterizedType {

                        /**
                         * The type pool that is used for locating a generic type.
                         */
                        private final TypePool typePool;

                        /**
                         * The type variable source to use for resolving type variables.
                         */
                        private final TypeVariableSource typeVariableSource;

                        /**
                         * This type's type path.
                         */
                        private final String typePath;

                        /**
                         * A mapping of the represent type's annotation tokens.
                         */
                        private final Map<String, List<AnnotationToken>> annotationTokens;

                        /**
                         * The binary name of the raw type.
                         */
                        private final String name;

                        /**
                         * A list of type tokens representing this type's bounds.
                         */
                        private final List<GenericTypeToken> parameterTypeTokens;

                        /**
                         * Creates a new description of a parameterized type.
                         *
                         * @param typePool            The type pool that is used for locating a generic type.
                         * @param typeVariableSource  The type variable source to use for resolving type variables.
                         * @param typePath            This type's type path.
                         * @param annotationTokens    A mapping of the represent type's annotation tokens,
                         * @param name                The binary name of the raw type.
                         * @param parameterTypeTokens A list of type tokens representing this type's bounds.
                         */
                        protected LazyParameterizedType(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens, String name, List<GenericTypeToken> parameterTypeTokens) {
                            this.typePool = typePool;
                            this.typeVariableSource = typeVariableSource;
                            this.typePath = typePath;
                            this.annotationTokens = annotationTokens;
                            this.name = name;
                            this.parameterTypeTokens = parameterTypeTokens;
                        }

                        public TypeDescription asErasure() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList.Generic getTypeArguments() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        @MaybeNull
                        public Generic getOwnerType() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A lazy list of type tokens.
                 */
                class LazyTokenList extends TypeList.Generic.AbstractBase {

                    /**
                     * The type pool that is used for locating a generic type.
                     */
                    private final TypePool typePool;

                    /**
                     * The type variable source to use for resolving type variables.
                     */
                    private final TypeVariableSource typeVariableSource;

                    /**
                     * The represented types' type path to which an index step is added upon resolution.
                     */
                    private final String typePath;

                    /**
                     * A mapping of the represent types' annotation tokens.
                     */
                    private final Map<String, List<AnnotationToken>> annotationTokens;

                    /**
                     * A list of type tokens this list represents.
                     */
                    private final List<GenericTypeToken> genericTypeTokens;

                    /**
                     * Creates a new type list that represents a list of tokenized types.
                     *
                     * @param typePool           The type pool that is used for locating a generic type.
                     * @param typeVariableSource The type variable source to use for resolving type variables.
                     * @param typePath           The represented types' type path to which an index step is added upon resolution.
                     * @param annotationTokens   A mapping of the represent types' annotation tokens,
                     * @param genericTypeTokens  A list of type tokens this list represents.
                     */
                    protected LazyTokenList(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens, List<GenericTypeToken> genericTypeTokens) {
                        this.typePool = typePool;
                        this.typeVariableSource = typeVariableSource;
                        this.typePath = typePath;
                        this.annotationTokens = annotationTokens;
                        this.genericTypeTokens = genericTypeTokens;
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A generic type description representing a tokenized wildcard bound.
                     */
                    protected static class ForWildcardBound extends TypeList.Generic.AbstractBase {

                        /**
                         * The type pool that is used for locating a generic type.
                         */
                        private final TypePool typePool;

                        /**
                         * The type variable source to use for resolving type variables.
                         */
                        private final TypeVariableSource typeVariableSource;

                        /**
                         * The represented types' type path to which a wildcard step is added upon resolution.
                         */
                        private final String typePath;

                        /**
                         * A mapping of the represent types' annotation tokens.
                         */
                        private final Map<String, List<AnnotationToken>> annotationTokens;

                        /**
                         * A token representing the wildcard's bound.
                         */
                        private final GenericTypeToken genericTypeToken;

                        /**
                         * @param typePool           The type pool that is used for locating a generic type.
                         * @param typeVariableSource The type variable source to use for resolving type variables.
                         * @param typePath           The represented types' type path to which a wildcard step is added upon resolution.
                         * @param annotationTokens   A mapping of the represent types' annotation tokens,
                         * @param genericTypeToken   A token representing the wildcard's bound.
                         */
                        protected ForWildcardBound(TypePool typePool, TypeVariableSource typeVariableSource, String typePath, Map<String, List<AnnotationToken>> annotationTokens, GenericTypeToken genericTypeToken) {
                            this.typePool = typePool;
                            this.typeVariableSource = typeVariableSource;
                            this.typePath = typePath;
                            this.annotationTokens = annotationTokens;
                            this.genericTypeToken = genericTypeToken;
                        }

                        public Generic get(int index) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public int size() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }

            /**
             * A token for representing collected data on an annotation.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class AnnotationToken {

                /**
                 * The descriptor of the represented annotation.
                 */
                private final String descriptor;

                /**
                 * A map of annotation value names to their value representations.
                 */
                private final Map<String, AnnotationValue<?, ?>> values;

                /**
                 * Creates a new annotation token.
                 *
                 * @param descriptor The descriptor of the represented annotation.
                 * @param values     A map of annotation value names to their value representations.
                 */
                protected AnnotationToken(String descriptor, Map<String, AnnotationValue<?, ?>> values) {
                    this.descriptor = descriptor;
                    this.values = values;
                }

                protected String getBinaryName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Transforms this token into an annotation description.
                 *
                 * @param typePool The type pool to be used for looking up linked types.
                 * @return An optional description of this annotation's token.
                 */
                private Resolution toAnnotationDescription(TypePool typePool) {
                    TypePool.Resolution resolution = typePool.describe(getBinaryName());
                    return resolution.isResolved() ? new Resolution.Simple(new LazyAnnotationDescription(typePool, resolution.resolve(), values)) : new Resolution.Illegal(getBinaryName());
                }

                /**
                 * A resolution for an annotation tokens. Any annotation is suppressed if its type is not available.
                 * This conforms to the handling of the Java reflection API.
                 */
                protected interface Resolution {

                    /**
                     * Returns {@code true} if the represented annotation could be resolved.
                     *
                     * @return {@code true} if the represented annotation could be resolved.
                     */
                    boolean isResolved();

                    /**
                     * Returns the resolved annotation. This method throws an exception if this instance is not resolved.
                     *
                     * @return The resolved annotation. This method throws an exception if this instance is not resolved.
                     */
                    AnnotationDescription resolve();

                    /**
                     * A simple resolved annotation.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    class Simple implements Resolution {

                        /**
                         * The represented annotation description.
                         */
                        private final AnnotationDescription annotationDescription;

                        /**
                         * Creates a new simple resolution.
                         *
                         * @param annotationDescription The represented annotation description.
                         */
                        protected Simple(AnnotationDescription annotationDescription) {
                            this.annotationDescription = annotationDescription;
                        }

                        public boolean isResolved() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationDescription resolve() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * An illegal resolution.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    class Illegal implements Resolution {

                        /**
                         * The annotation's binary type name.
                         */
                        private final String annotationType;

                        /**
                         * Creates a new illegal resolution.
                         *
                         * @param annotationType The annotation's binary type name.
                         */
                        public Illegal(String annotationType) {
                            this.annotationType = annotationType;
                        }

                        public boolean isResolved() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationDescription resolve() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }

            /**
             * A token for module information.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class ModuleToken {

                /**
                 * The name of the module.
                 */
                private final String name;

                /**
                 * The modifiers of the module.
                 */
                private final int modifiers;

                /**
                 * The module version or {@code null} if no version was specified.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final String version;

                /**
                 * The module's main class or {@code null} if no main class was specified.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final String mainClass;

                /**
                 * The module's packages.
                 */
                private final Set<String> packages;

                /**
                 * The modules that this module requires.
                 */
                private final Map<String, ModuleDescription.Requires> requires;

                /**
                 * The packages that this module exports.
                 */
                private final Map<String, ModuleDescription.Exports> exports;

                /**
                 * The package that this module opens.
                 */
                private final Map<String, ModuleDescription.Opens> opens;

                /**
                 * The services that this module uses.
                 */
                private final Set<String> uses;

                /**
                 * The services that this module provides.
                 */
                private final Map<String, ModuleDescription.Provides> provides;

                /**
                 * Creates a new module token.
                 *
                 * @param name      The name of the module.
                 * @param modifiers The modifiers of the module.
                 * @param version   The module version or {@code null} if no version was specified.
                 * @param mainClass The module's main class or {@code null} if no main class was specified.
                 * @param packages  The module's packages.
                 * @param requires  The modules that this module requires.
                 * @param exports   The packages that this module exports.
                 * @param opens     The package that this module opens.
                 * @param uses      The services that this module uses.
                 * @param provides  The services that this module provides.
                 */
                protected ModuleToken(String name, int modifiers, @MaybeNull String version, @MaybeNull String mainClass, Set<String> packages, Map<String, ModuleDescription.Requires> requires, Map<String, ModuleDescription.Exports> exports, Map<String, ModuleDescription.Opens> opens, Set<String> uses, Map<String, ModuleDescription.Provides> provides) {
                    this.name = name;
                    this.modifiers = modifiers;
                    this.version = version;
                    this.mainClass = mainClass;
                    this.packages = packages;
                    this.requires = requires;
                    this.exports = exports;
                    this.opens = opens;
                    this.uses = uses;
                    this.provides = provides;
                }

                /**
                 * Resolves this token to a module description.
                 *
                 * @param lazyTypeDescription The lazy type description that this token belongs to.
                 * @return An appropriate lazy module description.
                 */
                private LazyModuleDescription toModuleDescription(LazyTypeDescription lazyTypeDescription) {
                    return lazyTypeDescription.new LazyModuleDescription(name, modifiers, version, mainClass, packages, requires, exports, opens, uses, provides);
                }
            }

            /**
             * A token for representing collected data on a field.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class FieldToken {

                /**
                 * The name of the field.
                 */
                private final String name;

                /**
                 * The modifiers of the represented field.
                 */
                private final int modifiers;

                /**
                 * The descriptor of the field.
                 */
                private final String descriptor;

                /**
                 * The field's generic signature as found in the class file or {@code null} if the field is not generic.
                 */
                @UnknownNull
                private final String genericSignature;

                /**
                 * The resolution of this field's generic type.
                 */
                private final GenericTypeToken.Resolution.ForField signatureResolution;

                /**
                 * A mapping of the field type's type annotation tokens.
                 */
                private final Map<String, List<AnnotationToken>> typeAnnotationTokens;

                /**
                 * A list of annotation tokens representing the annotations of the represented field.
                 */
                private final List<AnnotationToken> annotationTokens;

                /**
                 * Creates a new field token.
                 *
                 * @param name                 The name of the field.
                 * @param modifiers            The modifiers of the represented field.
                 * @param descriptor           The descriptor of the field.
                 * @param genericSignature     The field's generic signature as found in the class file or {@code null} if the field is not generic.
                 * @param typeAnnotationTokens A mapping of the field type's type annotation tokens.
                 * @param annotationTokens     A list of annotation tokens representing the annotations of the represented field.
                 */
                protected FieldToken(String name, int modifiers, String descriptor, @MaybeNull String genericSignature, Map<String, List<AnnotationToken>> typeAnnotationTokens, List<AnnotationToken> annotationTokens) {
                    this.modifiers = modifiers & ~Opcodes.ACC_DEPRECATED;
                    this.name = name;
                    this.descriptor = descriptor;
                    this.genericSignature = genericSignature;
                    signatureResolution = RAW_TYPES ? GenericTypeToken.Resolution.Raw.INSTANCE : GenericTypeExtractor.ForSignature.OfField.extract(genericSignature);
                    this.typeAnnotationTokens = typeAnnotationTokens;
                    this.annotationTokens = annotationTokens;
                }

                /**
                 * Transforms this token into a lazy field description.
                 *
                 * @param lazyTypeDescription The lazy type description to attach this field description to.
                 * @return A field description resembling this field token.
                 */
                private LazyFieldDescription toFieldDescription(LazyTypeDescription lazyTypeDescription) {
                    return lazyTypeDescription.new LazyFieldDescription(name, modifiers, descriptor, genericSignature, signatureResolution, typeAnnotationTokens, annotationTokens);
                }
            }

            /**
             * A token for representing collected data on a method.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class MethodToken {

                /**
                 * The internal name of the represented method.
                 */
                private final String name;

                /**
                 * The modifiers of the represented method.
                 */
                private final int modifiers;

                /**
                 * The descriptor of the represented method.
                 */
                private final String descriptor;

                /**
                 * The methods's generic signature as found in the class file or {@code null} if the method is not generic.
                 */
                @UnknownNull
                private final String genericSignature;

                /**
                 * The generic type resolution of this method.
                 */
                private final GenericTypeToken.Resolution.ForMethod signatureResolution;

                /**
                 * An array of internal names of the exceptions of the represented method or {@code null} if there
                 * are no such exceptions.
                 */
                @MaybeNull
                private final String[] exceptionName;

                /**
                 * A mapping of the type variables' type annotation tokens by their indices.
                 */
                private final Map<Integer, Map<String, List<AnnotationToken>>> typeVariableAnnotationTokens;

                /**
                 * A mapping of the type variables' type bounds' type annotation tokens by their indices and each variable's index.
                 */
                private final Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> typeVariableBoundAnnotationTokens;

                /**
                 * A mapping of the return type's type variable tokens.
                 */
                private final Map<String, List<AnnotationToken>> returnTypeAnnotationTokens;

                /**
                 * A mapping of the parameter types' type annotation tokens by their indices.
                 */
                private final Map<Integer, Map<String, List<AnnotationToken>>> parameterTypeAnnotationTokens;

                /**
                 * A mapping of the exception types' type annotation tokens by their indices.
                 */
                private final Map<Integer, Map<String, List<AnnotationToken>>> exceptionTypeAnnotationTokens;

                /**
                 * A mapping of the receiver type's annotation tokens.
                 */
                private final Map<String, List<AnnotationToken>> receiverTypeAnnotationTokens;

                /**
                 * A list of annotation tokens that are present on the represented method.
                 */
                private final List<AnnotationToken> annotationTokens;

                /**
                 * A map of parameter indices to tokens that represent their annotations.
                 */
                private final Map<Integer, List<AnnotationToken>> parameterAnnotationTokens;

                /**
                 * A list of tokens describing meta data of the method's parameters.
                 */
                private final List<ParameterToken> parameterTokens;

                /**
                 * The default value of this method or {@code null} if there is no such value.
                 */
                @UnknownNull
                private final AnnotationValue<?, ?> defaultValue;

                /**
                 * Creates a new method token.
                 *
                 * @param name                              The name of the method.
                 * @param modifiers                         The modifiers of the represented method.
                 * @param descriptor                        The descriptor of the represented method.
                 * @param genericSignature                  The methods's generic signature as found in the class file or {@code null} if the method is not generic.
                 * @param exceptionName                     An array of internal names of the exceptions of the represented method or {@code null} if
                 *                                          there are no such exceptions.
                 * @param typeVariableAnnotationTokens      A mapping of the type variables' type annotation tokens by their indices.
                 * @param typeVariableBoundAnnotationTokens A mapping of the type variables' type bounds' type annotation tokens by their
                 *                                          index and each variable's index.
                 * @param returnTypeAnnotationTokens        A mapping of the return type's type variable tokens.
                 * @param parameterTypeAnnotationTokens     A mapping of the parameter types' type annotation tokens by their indices.
                 * @param exceptionTypeAnnotationTokens     A mapping of the exception types' type annotation tokens by their indices.
                 * @param receiverTypeAnnotationTokens      A mapping of the receiver type's annotation tokens.
                 * @param annotationTokens                  A list of annotation tokens that are present on the represented method.
                 * @param parameterAnnotationTokens         A map of parameter indices to tokens that represent their annotations.
                 * @param parameterTokens                   A list of tokens describing meta data of the method's parameters.
                 * @param defaultValue                      The default value of this method or {@code null} if there is no such value.
                 */
                protected MethodToken(String name, int modifiers, String descriptor, @MaybeNull String genericSignature, @MaybeNull String[] exceptionName, Map<Integer, Map<String, List<AnnotationToken>>> typeVariableAnnotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> typeVariableBoundAnnotationTokens, Map<String, List<AnnotationToken>> returnTypeAnnotationTokens, Map<Integer, Map<String, List<AnnotationToken>>> parameterTypeAnnotationTokens, Map<Integer, Map<String, List<AnnotationToken>>> exceptionTypeAnnotationTokens, Map<String, List<AnnotationToken>> receiverTypeAnnotationTokens, List<AnnotationToken> annotationTokens, Map<Integer, List<AnnotationToken>> parameterAnnotationTokens, List<ParameterToken> parameterTokens, @MaybeNull AnnotationValue<?, ?> defaultValue) {
                    this.modifiers = modifiers & ~Opcodes.ACC_DEPRECATED;
                    this.name = name;
                    this.descriptor = descriptor;
                    this.genericSignature = genericSignature;
                    signatureResolution = RAW_TYPES ? GenericTypeToken.Resolution.Raw.INSTANCE : GenericTypeExtractor.ForSignature.OfMethod.extract(genericSignature);
                    this.exceptionName = exceptionName;
                    this.typeVariableAnnotationTokens = typeVariableAnnotationTokens;
                    this.typeVariableBoundAnnotationTokens = typeVariableBoundAnnotationTokens;
                    this.returnTypeAnnotationTokens = returnTypeAnnotationTokens;
                    this.parameterTypeAnnotationTokens = parameterTypeAnnotationTokens;
                    this.exceptionTypeAnnotationTokens = exceptionTypeAnnotationTokens;
                    this.receiverTypeAnnotationTokens = receiverTypeAnnotationTokens;
                    this.annotationTokens = annotationTokens;
                    this.parameterAnnotationTokens = parameterAnnotationTokens;
                    this.parameterTokens = parameterTokens;
                    this.defaultValue = defaultValue;
                }

                /**
                 * Transforms this method token to a method description that is attached to a lazy type description.
                 *
                 * @param lazyTypeDescription The lazy type description to attach this method description to.
                 * @return A method description representing this method token.
                 */
                private MethodDescription.InDefinedShape toMethodDescription(LazyTypeDescription lazyTypeDescription) {
                    return lazyTypeDescription.new LazyMethodDescription(name, modifiers, descriptor, genericSignature, signatureResolution, exceptionName, typeVariableAnnotationTokens, typeVariableBoundAnnotationTokens, returnTypeAnnotationTokens, parameterTypeAnnotationTokens, exceptionTypeAnnotationTokens, receiverTypeAnnotationTokens, annotationTokens, parameterAnnotationTokens, parameterTokens, defaultValue);
                }

                /**
                 * A token representing a method's parameter.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class ParameterToken {

                    /**
                     * Donates an unknown name of a parameter.
                     */
                    @AlwaysNull
                    protected static final String NO_NAME = null;

                    /**
                     * Donates an unknown modifier of a parameter.
                     */
                    @AlwaysNull
                    protected static final Integer NO_MODIFIERS = null;

                    /**
                     * The name of the parameter or {@code null} if no explicit name for this parameter is known.
                     */
                    @MaybeNull
                    @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                    private final String name;

                    /**
                     * The modifiers of the parameter or {@code null} if no modifiers are known for this parameter.
                     */
                    @MaybeNull
                    @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                    private final Integer modifiers;

                    /**
                     * Creates a parameter token for a parameter without an explicit name and without specific modifiers.
                     */
                    protected ParameterToken() {
                        this(NO_NAME);
                    }

                    /**
                     * Creates a parameter token for a parameter with an explicit name and without specific modifiers.
                     *
                     * @param name The name of the parameter.
                     */
                    protected ParameterToken(@MaybeNull String name) {
                        this(name, NO_MODIFIERS);
                    }

                    /**
                     * Creates a parameter token for a parameter with an explicit name and with specific modifiers.
                     *
                     * @param name      The name of the parameter.
                     * @param modifiers The modifiers of the parameter.
                     */
                    protected ParameterToken(@MaybeNull String name, @MaybeNull Integer modifiers) {
                        this.name = name;
                        this.modifiers = modifiers;
                    }

                    @MaybeNull
                    protected String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @MaybeNull
                    protected Integer getModifiers() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A token representing a record component.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class RecordComponentToken {

                /**
                 * The record component's name.
                 */
                private final String name;

                /**
                 * The record component's descriptor.
                 */
                private final String descriptor;

                /**
                 * The record component's generic signature or {@code null} if it is non-generic.
                 */
                @UnknownNull
                private final String genericSignature;

                /**
                 * The record component's signature resolution.
                 */
                private final GenericTypeToken.Resolution.ForRecordComponent signatureResolution;

                /**
                 * A mapping of the record component's type annotations.
                 */
                private final Map<String, List<AnnotationToken>> typeAnnotationTokens;

                /**
                 * A list of the record component's annotations.
                 */
                private final List<AnnotationToken> annotationTokens;

                /**
                 * Creates a new record component token.
                 *
                 * @param name                 The record component's name.
                 * @param descriptor           The record component's descriptor.
                 * @param genericSignature     The record component's generic signature or {@code null} if it is non-generic.
                 * @param typeAnnotationTokens A mapping of the record component's type annotations.
                 * @param annotationTokens     A list of the record component's annotations.
                 */
                protected RecordComponentToken(String name, String descriptor, @MaybeNull String genericSignature, Map<String, List<AnnotationToken>> typeAnnotationTokens, List<AnnotationToken> annotationTokens) {
                    this.name = name;
                    this.descriptor = descriptor;
                    this.genericSignature = genericSignature;
                    signatureResolution = RAW_TYPES ? GenericTypeToken.Resolution.Raw.INSTANCE : GenericTypeExtractor.ForSignature.OfRecordComponent.extract(genericSignature);
                    this.typeAnnotationTokens = typeAnnotationTokens;
                    this.annotationTokens = annotationTokens;
                }

                /**
                 * Transforms this record component token to a record component description that is attached to a lazy type description.
                 *
                 * @param lazyTypeDescription The lazy type description to attach this record component description to.
                 * @return A record component description representing this record component token.
                 */
                private RecordComponentDescription.InDefinedShape toRecordComponentDescription(LazyTypeDescription lazyTypeDescription) {
                    return lazyTypeDescription.new LazyRecordComponentDescription(name, descriptor, genericSignature, signatureResolution, typeAnnotationTokens, annotationTokens);
                }
            }

            /**
             * A lazy description of an annotation that looks up types from a type pool when required.
             */
            private static class LazyAnnotationDescription extends AnnotationDescription.AbstractBase {

                /**
                 * The type pool for looking up type references.
                 */
                protected final TypePool typePool;

                /**
                 * The type of this annotation.
                 */
                private final TypeDescription annotationType;

                /**
                 * A map of annotation values by their property name.
                 */
                protected final Map<String, AnnotationValue<?, ?>> values;

                /**
                 * Creates a new lazy annotation description.
                 *
                 * @param typePool       The type pool to be used for looking up linked types.
                 * @param annotationType The annotation's type.
                 * @param values         A map of annotation value names to their value representations.
                 */
                private LazyAnnotationDescription(TypePool typePool, TypeDescription annotationType, Map<String, AnnotationValue<?, ?>> values) {
                    this.typePool = typePool;
                    this.annotationType = annotationType;
                    this.values = values;
                }

                protected static AnnotationList asListOfNullable(TypePool typePool, @MaybeNull List<? extends AnnotationToken> tokens) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                protected static AnnotationList asList(TypePool typePool, List<? extends AnnotationToken> tokens) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationValue<?, ?> getValue(MethodDescription.InDefinedShape property) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription getAnnotationType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public <T extends Annotation> Loadable<T> prepare(Class<T> annotationType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A loadable version of a lazy annotation description.
                 *
                 * @param <S> The annotation type.
                 */
                private static class Loadable<S extends Annotation> extends LazyAnnotationDescription implements AnnotationDescription.Loadable<S> {

                    /**
                     * The loaded annotation type.
                     */
                    private final Class<S> annotationType;

                    /**
                     * Creates a new loadable version of a lazy annotation.
                     *
                     * @param typePool       The type pool to be used for looking up linked types.
                     * @param annotationType The annotation's loaded type.
                     * @param values         A map of annotation value names to their value representations.
                     */
                    private Loadable(TypePool typePool, Class<S> annotationType, Map<String, AnnotationValue<?, ?>> values) {
                        super(typePool, ForLoadedType.of(annotationType), values);
                        this.annotationType = annotationType;
                    }

                    public S load() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A list of annotations which allows for resolving the names of the annotations even if the annotations cannot be resolved.
                 */
                private static class UnresolvedAnnotationList extends AnnotationList.Explicit {

                    /**
                     * The list of represented annotation tokens.
                     */
                    private final List<? extends AnnotationToken> tokens;

                    /**
                     * Creates a list of unresolved annotations.
                     *
                     * @param annotationDescriptions The list of represented annotation descriptions.
                     * @param tokens                 The list of represented annotation tokens.
                     */
                    private UnresolvedAnnotationList(List<? extends AnnotationDescription> annotationDescriptions, List<? extends AnnotationToken> tokens) {
                        super(annotationDescriptions);
                        this.tokens = tokens;
                    }

                    @Override
                    public List<String> asTypeNames() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A proxy for a lazy annotation value.
             *
             * @param <U> The represented unloaded type.
             * @param <V> The represented loaded type.
             */
            private abstract static class LazyAnnotationValue<U, V> extends AnnotationValue.AbstractBase<U, V> {

                /**
                 * Resolves the actual annotation value.
                 *
                 * @return The actual annotation value.
                 */
                protected abstract AnnotationValue<U, V> doResolve();

                public State getState() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationValue<U, V> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public U resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Loaded<V> load(@MaybeNull ClassLoader classLoader) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                @CachedReturnPlugin.Enhance("hashCode")
                public int hashCode() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean equals(@MaybeNull Object other) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public String toString() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A proxy for a mismatched type for which the property is not yet know.
                 *
                 * @param <W> The represented unloaded type.
                 * @param <X> The represented loaded type.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                private static class ForMismatchedType<W, X> extends AbstractBase<W, X> {

                    /**
                     * The mismatched value.
                     */
                    private final String value;

                    /**
                     * The mismatched array type.
                     */
                    private final Sort sort;

                    /**
                     * Creates a new mismatched type proxy.
                     *
                     * @param value The mismatched value.
                     * @param sort  The mismatched array type.
                     */
                    private ForMismatchedType(String value, Sort sort) {
                        this.value = value;
                        this.sort = sort;
                    }

                    public State getState() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Sort getSort() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationValue<W, X> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public W resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Loaded<X> load(@MaybeNull ClassLoader classLoader) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy annotation value description for a type value.
                 */
                private static class ForTypeValue extends LazyAnnotationValue<TypeDescription, Class<?>> {

                    /**
                     * The type pool to query for the type.
                     */
                    private final TypePool typePool;

                    /**
                     * The type's binary name.
                     */
                    private final String typeName;

                    /**
                     * Creates a new lazy description of an annotation type constant.
                     *
                     * @param typePool The type pool to query for the type.
                     * @param typeName The type's binary name.
                     */
                    private ForTypeValue(TypePool typePool, String typeName) {
                        this.typePool = typePool;
                        this.typeName = typeName;
                    }

                    public Sort getSort() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @CachedReturnPlugin.Enhance("resolved")
                    @SuppressWarnings({ "unchecked", "rawtypes" })
                    protected AnnotationValue<TypeDescription, Class<?>> doResolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy annotation value description for an annotation value.
                 */
                private static class ForAnnotationValue extends LazyAnnotationValue<AnnotationDescription, Annotation> {

                    /**
                     * The type pool to use for resolving the annotation type.
                     */
                    private final TypePool typePool;

                    /**
                     * The annotation token.
                     */
                    private final AnnotationToken annotationToken;

                    /**
                     * Creates a new lazy annotation value.
                     *
                     * @param typePool        The type pool to use for resolving the annotation type.
                     * @param annotationToken The annotation token.
                     */
                    private ForAnnotationValue(TypePool typePool, AnnotationToken annotationToken) {
                        this.typePool = typePool;
                        this.annotationToken = annotationToken;
                    }

                    public Sort getSort() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @CachedReturnPlugin.Enhance("resolved")
                    protected AnnotationValue<AnnotationDescription, Annotation> doResolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy annotation value description for an enumeration value.
                 */
                private static class ForEnumerationValue extends LazyAnnotationValue<EnumerationDescription, Enum<?>> {

                    /**
                     * The type pool to use for looking up types.
                     */
                    private final TypePool typePool;

                    /**
                     * The binary name of the enumeration type.
                     */
                    private final String typeName;

                    /**
                     * The name of the enumeration.
                     */
                    private final String value;

                    /**
                     * Creates a lazy annotation value description for an enumeration.
                     *
                     * @param typePool The type pool to use for looking up types.
                     * @param typeName The binary name of the enumeration type.
                     * @param value    The name of the enumeration.
                     */
                    private ForEnumerationValue(TypePool typePool, String typeName, String value) {
                        this.typePool = typePool;
                        this.typeName = typeName;
                        this.value = value;
                    }

                    public Sort getSort() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @CachedReturnPlugin.Enhance("resolved")
                    @SuppressWarnings({ "unchecked", "rawtypes" })
                    protected AnnotationValue<EnumerationDescription, Enum<?>> doResolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy projection of an annotation value that contains an array of values.
                 */
                private static class ForArray extends LazyAnnotationValue<Object, Object> {

                    /**
                     * The type pool to use for looking up types.
                     */
                    private final TypePool typePool;

                    /**
                     * A reference to the component type.
                     */
                    private final ComponentTypeReference componentTypeReference;

                    /**
                     * A list of all values of this array value in their order.
                     */
                    private final List<AnnotationValue<?, ?>> values;

                    /**
                     * Creates a lazy projection for a non-primitive array.
                     *
                     * @param typePool               The type pool to use for looking up types.
                     * @param componentTypeReference A reference to the component type.
                     * @param values                 A list of all values of this array value in their order.
                     */
                    private ForArray(TypePool typePool, ComponentTypeReference componentTypeReference, List<AnnotationValue<?, ?>> values) {
                        this.typePool = typePool;
                        this.componentTypeReference = componentTypeReference;
                        this.values = values;
                    }

                    public Sort getSort() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @CachedReturnPlugin.Enhance("resolved")
                    protected AnnotationValue<Object, Object> doResolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * An implementation of a {@link PackageDescription} that only
             * loads its annotations on requirement.
             */
            private static class LazyPackageDescription extends PackageDescription.AbstractBase {

                /**
                 * The type pool to use for look-ups.
                 */
                private final TypePool typePool;

                /**
                 * The name of the package.
                 */
                private final String name;

                /**
                 * Creates a new lazy package description.
                 *
                 * @param typePool The type pool to use for look-ups.
                 * @param name     The name of the package.
                 */
                private LazyPackageDescription(TypePool typePool, String name) {
                    this.typePool = typePool;
                    this.name = name;
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A list that is constructing {@link LazyTypeDescription}s.
             */
            protected static class LazyTypeList extends TypeList.AbstractBase {

                /**
                 * The type pool to use for locating types.
                 */
                private final TypePool typePool;

                /**
                 * A list of type descriptors that this list represents.
                 */
                private final List<String> descriptors;

                /**
                 * Creates a list of lazy type descriptions.
                 *
                 * @param typePool    The type pool to use for locating types.
                 * @param descriptors A list of type descriptors that this list represents.
                 */
                protected LazyTypeList(TypePool typePool, List<String> descriptors) {
                    this.typePool = typePool;
                    this.descriptors = descriptors;
                }

                public TypeDescription get(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int size() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public String[] toInternalNames() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int getStackSize() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy list that represents all nest members of the represented type.
             */
            protected static class LazyNestMemberList extends TypeList.AbstractBase {

                /**
                 * The type for which the nest members are represented.
                 */
                private final TypeDescription typeDescription;

                /**
                 * The type pool to use for looking up types.
                 */
                private final TypePool typePool;

                /**
                 * The binary names of all nest members of this nest mate group excluding the represented type.
                 */
                private final List<String> nestMembers;

                /**
                 * Creates a new lazy type list of all nest members of this group.
                 *
                 * @param typeDescription The type for which the nest members are represented.
                 * @param typePool        The type pool to use for looking up types.
                 * @param nestMembers     The binary names of all nest members of this nest mate group excluding the represented type.
                 */
                protected LazyNestMemberList(TypeDescription typeDescription, TypePool typePool, List<String> nestMembers) {
                    this.typeDescription = typeDescription;
                    this.typePool = typePool;
                    this.nestMembers = nestMembers;
                }

                public TypeDescription get(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int size() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String[] toInternalNames() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int getStackSize() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A representation of a generic type that is described by a {@link GenericTypeToken}.
             */
            protected static class TokenizedGenericType extends Generic.LazyProjection.WithEagerNavigation {

                /**
                 * The type pool to use for locating referenced types.
                 */
                private final TypePool typePool;

                /**
                 * The token that describes the represented generic type.
                 */
                private final GenericTypeToken genericTypeToken;

                /**
                 * A descriptor of the generic type's raw type.
                 */
                private final String rawTypeDescriptor;

                /**
                 * The tokenized type's type annotation tokens.
                 */
                private final Map<String, List<AnnotationToken>> annotationTokens;

                /**
                 * The closest type variable source of this generic type's declaration context.
                 */
                private final TypeVariableSource typeVariableSource;

                /**
                 * Creates a new tokenized generic type.
                 *
                 * @param typePool           The type pool to use for locating referenced types.
                 * @param genericTypeToken   The token that describes the represented generic type.
                 * @param rawTypeDescriptor  A descriptor of the generic type's erasure.
                 * @param annotationTokens   The tokenized type's type annotation tokens.
                 * @param typeVariableSource The closest type variable source of this generic type's declaration context.
                 */
                protected TokenizedGenericType(TypePool typePool, GenericTypeToken genericTypeToken, String rawTypeDescriptor, Map<String, List<AnnotationToken>> annotationTokens, TypeVariableSource typeVariableSource) {
                    this.typePool = typePool;
                    this.genericTypeToken = genericTypeToken;
                    this.rawTypeDescriptor = rawTypeDescriptor;
                    this.annotationTokens = annotationTokens;
                    this.typeVariableSource = typeVariableSource;
                }

                protected static Generic of(TypePool typePool, GenericTypeToken genericTypeToken, String rawTypeDescriptor, @MaybeNull Map<String, List<AnnotationToken>> annotationTokens, TypeVariableSource typeVariableSource) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                protected static TypeDescription toErasure(TypePool typePool, String descriptor) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                @CachedReturnPlugin.Enhance("resolved")
                protected Generic resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @CachedReturnPlugin.Enhance("erasure")
                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A tokenized list of generic types.
                 */
                protected static class TokenList extends TypeList.Generic.AbstractBase {

                    /**
                     * The type pool to use for locating types.
                     */
                    private final TypePool typePool;

                    /**
                     * Type tokens that describe the represented generic types.
                     */
                    private final List<GenericTypeToken> genericTypeTokens;

                    /**
                     * A list of the generic types' erasures.
                     */
                    private final List<String> rawTypeDescriptors;

                    /**
                     * The closest type variable source of this generic type's declaration context.
                     */
                    private final TypeVariableSource typeVariableSource;

                    /**
                     * A mapping of each type's type annotation tokens by its index.
                     */
                    private final Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens;

                    /**
                     * Creates a list of tokenized generic types.
                     *
                     * @param typePool           The type pool to use for locating type descriptions.
                     * @param genericTypeTokens  A list of tokens describing the represented generic types.
                     * @param annotationTokens   A mapping of each type's type annotation tokens by its index.
                     * @param rawTypeDescriptors A list of the generic types' erasures.
                     * @param typeVariableSource The closest type variable source of this generic type's declaration context.
                     */
                    private TokenList(TypePool typePool, List<GenericTypeToken> genericTypeTokens, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, List<String> rawTypeDescriptors, TypeVariableSource typeVariableSource) {
                        this.typePool = typePool;
                        this.genericTypeTokens = genericTypeTokens;
                        this.annotationTokens = annotationTokens;
                        this.rawTypeDescriptors = rawTypeDescriptors;
                        this.typeVariableSource = typeVariableSource;
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeList asErasures() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A list of tokenized type variables.
                 */
                protected static class TypeVariableList extends TypeList.Generic.AbstractBase {

                    /**
                     * The type pool to use for locating types.
                     */
                    private final TypePool typePool;

                    /**
                     * Type tokens that describe the represented type variables.
                     */
                    private final List<GenericTypeToken.OfFormalTypeVariable> typeVariables;

                    /**
                     * The type variable source of the represented type variables.
                     */
                    private final TypeVariableSource typeVariableSource;

                    /**
                     * A mapping of the type variables' type annotation tokens by their indices.
                     */
                    private final Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens;

                    /**
                     * A mapping of the type variables' bound types' annotation tokens by their indices and each type variable's index..
                     */
                    private final Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> boundAnnotationTokens;

                    /**
                     * Creates a list of type variables.
                     *
                     * @param typePool              The type pool to use for locating types.
                     * @param typeVariables         Type tokens that describe the represented generic types.
                     * @param typeVariableSource    The type variable source of the represented type variables.
                     * @param annotationTokens      A mapping of the type variables' type annotation tokens by their indices.
                     * @param boundAnnotationTokens A mapping of the type variables' bound types' annotation tokens by their indices
                     *                              and each type variable's index.
                     */
                    protected TypeVariableList(TypePool typePool, List<GenericTypeToken.OfFormalTypeVariable> typeVariables, TypeVariableSource typeVariableSource, Map<Integer, Map<String, List<AnnotationToken>>> annotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> boundAnnotationTokens) {
                        this.typePool = typePool;
                        this.typeVariables = typeVariables;
                        this.typeVariableSource = typeVariableSource;
                        this.annotationTokens = annotationTokens;
                        this.boundAnnotationTokens = boundAnnotationTokens;
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy description of a non-well-defined described generic type.
                 */
                protected static class Malformed extends LazyProjection.WithEagerNavigation {

                    /**
                     * The type pool to use for locating types.
                     */
                    private final TypePool typePool;

                    /**
                     * The descriptor of the type erasure.
                     */
                    private final String rawTypeDescriptor;

                    /**
                     * Creates a lazy description of a non-well-defined described generic type.
                     *
                     * @param typePool          The type pool to use for locating types.
                     * @param rawTypeDescriptor The descriptor of the type erasure.
                     */
                    protected Malformed(TypePool typePool, String rawTypeDescriptor) {
                        this.typePool = typePool;
                        this.rawTypeDescriptor = rawTypeDescriptor;
                    }

                    @Override
                    protected Generic resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeDescription asErasure() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A tokenized list of non-well-defined generic types.
                     */
                    protected static class TokenList extends TypeList.Generic.AbstractBase {

                        /**
                         * The type pool to use for locating types.
                         */
                        private final TypePool typePool;

                        /**
                         * A list of descriptors of the list's types' erasures.
                         */
                        private final List<String> rawTypeDescriptors;

                        /**
                         * Creates a new tokenized list of generic types.
                         *
                         * @param typePool           The type pool to use for locating types.
                         * @param rawTypeDescriptors A list of descriptors of the list's types' erasures.
                         */
                        protected TokenList(TypePool typePool, List<String> rawTypeDescriptors) {
                            this.typePool = typePool;
                            this.rawTypeDescriptors = rawTypeDescriptors;
                        }

                        public Generic get(int index) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public int size() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeList asErasures() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }

            /**
             * A lazy description of a module.
             */
            private class LazyModuleDescription extends ModuleDescription.AbstractBase {

                /**
                 * The name of the module.
                 */
                private final String name;

                /**
                 * The modifiers of the module.
                 */
                private final int modifiers;

                /**
                 * The module version or {@code null} if no version was specified.
                 */
                @MaybeNull
                private final String version;

                /**
                 * The module's main class or {@code null} if no main class was specified.
                 */
                @MaybeNull
                private final String mainClass;

                /**
                 * The module's packages.
                 */
                private final Set<String> packages;

                /**
                 * The modules that this module requires.
                 */
                private final Map<String, ModuleDescription.Requires> requires;

                /**
                 * The packages that this module exports.
                 */
                private final Map<String, ModuleDescription.Exports> exports;

                /**
                 * The package that this module opens.
                 */
                private final Map<String, ModuleDescription.Opens> opens;

                /**
                 * The services that this module uses.
                 */
                private final Set<String> uses;

                /**
                 * The services that this module provides.
                 */
                private final Map<String, ModuleDescription.Provides> provides;

                /**
                 * Creates a new lazy module description.
                 *
                 * @param name      The name of the module.
                 * @param modifiers The modifiers of the module.
                 * @param version   The module version or {@code null} if no version was specified.
                 * @param mainClass The module's main class or {@code null} if no main class was specified.
                 * @param packages  The module's packages.
                 * @param requires  The modules that this module requires.
                 * @param exports   The packages that this module exports.
                 * @param opens     The package that this module opens.
                 * @param uses      The services that this module uses.
                 * @param provides  The services that this module provides.
                 */
                protected LazyModuleDescription(String name, int modifiers, @MaybeNull String version, @MaybeNull String mainClass, Set<String> packages, Map<String, ModuleDescription.Requires> requires, Map<String, ModuleDescription.Exports> exports, Map<String, ModuleDescription.Opens> opens, Set<String> uses, Map<String, ModuleDescription.Provides> provides) {
                    this.name = name;
                    this.modifiers = modifiers;
                    this.version = version;
                    this.mainClass = mainClass;
                    this.packages = packages;
                    this.requires = requires;
                    this.exports = exports;
                    this.opens = opens;
                    this.uses = uses;
                    this.provides = provides;
                }

                @MaybeNull
                public String getVersion() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public String getMainClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Set<String> getPackages() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Set<String> getUses() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Map<String, ModuleDescription.Exports> getExports() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Map<String, ModuleDescription.Opens> getOpens() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Map<String, ModuleDescription.Requires> getRequires() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Map<String, ModuleDescription.Provides> getProvides() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int getModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getActualName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy field description that only resolved type references when required.
             */
            private class LazyFieldDescription extends FieldDescription.InDefinedShape.AbstractBase {

                /**
                 * The name of the field.
                 */
                private final String name;

                /**
                 * The modifiers of the field.
                 */
                private final int modifiers;

                /**
                 * The descriptor of this field's type.
                 */
                private final String descriptor;

                /**
                 * The field's generic signature as found in the class file or {@code null} if the field is not generic.
                 */
                @MaybeNull
                private final String genericSignature;

                /**
                 * A resolution of this field's generic type.
                 */
                private final GenericTypeToken.Resolution.ForField signatureResolution;

                /**
                 * A mapping of the field type's type annotation tokens.
                 */
                private final Map<String, List<AnnotationToken>> typeAnnotationTokens;

                /**
                 * A list of annotation descriptions of this field.
                 */
                private final List<AnnotationToken> annotationTokens;

                /**
                 * Creates a new lazy field description.
                 *
                 * @param name                 The name of the field.
                 * @param modifiers            The modifiers of the field.
                 * @param descriptor           The descriptor of this field's type.
                 * @param genericSignature     The field's generic signature as found in the class file or {@code null} if the field is not generic.
                 * @param signatureResolution  A resolution of this field's generic type.
                 * @param typeAnnotationTokens A mapping of the field type's type annotation tokens.
                 * @param annotationTokens     A list of annotation descriptions of this field.
                 */
                private LazyFieldDescription(String name, int modifiers, String descriptor, @MaybeNull String genericSignature, GenericTypeToken.Resolution.ForField signatureResolution, Map<String, List<AnnotationToken>> typeAnnotationTokens, List<AnnotationToken> annotationTokens) {
                    this.modifiers = modifiers;
                    this.name = name;
                    this.descriptor = descriptor;
                    this.genericSignature = genericSignature;
                    this.signatureResolution = signatureResolution;
                    this.typeAnnotationTokens = typeAnnotationTokens;
                    this.annotationTokens = annotationTokens;
                }

                public Generic getType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Nonnull
                public TypeDescription getDeclaringType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int getModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public String getDescriptor() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public String getGenericSignature() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy representation of a method that resolves references to types only on demand.
             */
            private class LazyMethodDescription extends MethodDescription.InDefinedShape.AbstractBase {

                /**
                 * The internal name of this method.
                 */
                private final String internalName;

                /**
                 * The modifiers of this method.
                 */
                private final int modifiers;

                /**
                 * The descriptor of the return type.
                 */
                private final String returnTypeDescriptor;

                /**
                 * The method's generic signature as found in the class file or {@code null} if the method is not generic.
                 */
                @MaybeNull
                private final String genericSignature;

                /**
                 * The generic type token of this method.
                 */
                private final GenericTypeToken.Resolution.ForMethod signatureResolution;

                /**
                 * A list of type descriptions of this method's parameters.
                 */
                private final List<String> parameterTypeDescriptors;

                /**
                 * A list of type descriptions of this method's exception types.
                 */
                private final List<String> exceptionTypeDescriptors;

                /**
                 * A mapping of the type variables' type annotation tokens by their indices.
                 */
                private final Map<Integer, Map<String, List<AnnotationToken>>> typeVariableAnnotationTokens;

                /**
                 * A mapping of the type variables' type bounds' type annotation tokens by their indices and each variable's index.
                 */
                private final Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> typeVariableBoundAnnotationTokens;

                /**
                 * A mapping of the return type's type variable tokens.
                 */
                private final Map<String, List<AnnotationToken>> returnTypeAnnotationTokens;

                /**
                 * A mapping of the parameter types' type annotation tokens by their indices.
                 */
                private final Map<Integer, Map<String, List<AnnotationToken>>> parameterTypeAnnotationTokens;

                /**
                 * A mapping of the exception types' type annotation tokens by their indices.
                 */
                private final Map<Integer, Map<String, List<AnnotationToken>>> exceptionTypeAnnotationTokens;

                /**
                 * A mapping of the receiver type's type annotation tokens.
                 */
                private final Map<String, List<AnnotationToken>> receiverTypeAnnotationTokens;

                /**
                 * The annotation tokens representing the method's annotations.
                 */
                private final List<AnnotationToken> annotationTokens;

                /**
                 * The annotation tokens representing the parameter's annotation. Every index can
                 * contain {@code null} if a parameter does not define any annotations.
                 */
                private final Map<Integer, List<AnnotationToken>> parameterAnnotationTokens;

                /**
                 * An array of parameter names which may be {@code null} if no explicit name is known for a parameter.
                 */
                private final String[] parameterNames;

                /**
                 * An array of parameter modifiers which may be {@code null} if no modifiers is known.
                 */
                private final Integer[] parameterModifiers;

                /**
                 * The default value of this method or {@code null} if no such value exists.
                 */
                @MaybeNull
                private final AnnotationValue<?, ?> defaultValue;

                /**
                 * Creates a new lazy method description.
                 *
                 * @param internalName                      The internal name of this method.
                 * @param modifiers                         The modifiers of the represented method.
                 * @param descriptor                        The method descriptor of this method.
                 * @param genericSignature                  The method's generic signature as found in the class file or {@code null} if the method is not generic.
                 * @param signatureResolution               The generic type token of this method.
                 * @param exceptionTypeInternalName         The internal names of the exceptions that are declared by this
                 *                                          method or {@code null} if no exceptions are declared by this
                 *                                          method.
                 * @param typeVariableAnnotationTokens      A mapping of the type variables' type annotation tokens by their indices.
                 * @param typeVariableBoundAnnotationTokens A mapping of the type variables' type bounds' type annotation tokens by their
                 *                                          index and each variable's index.
                 * @param returnTypeAnnotationTokens        A mapping of the return type's type variable tokens.
                 * @param parameterTypeAnnotationTokens     A mapping of the parameter types' type annotation tokens by their indices.
                 * @param exceptionTypeAnnotationTokens     A mapping of the exception types' type annotation tokens by their indices.
                 * @param receiverTypeAnnotationTokens      A mapping of the receiver type's type annotation tokens.
                 * @param annotationTokens                  The annotation tokens representing the method's annotations.
                 * @param parameterAnnotationTokens         The annotation tokens representing the parameter's annotation. Every
                 *                                          index can contain {@code null} if a parameter does not define any annotations.
                 * @param parameterTokens                   A list of parameter tokens which might be empty or even out of sync
                 *                                          with the actual parameters if the debugging information found in a
                 *                                          class was corrupt.
                 * @param defaultValue                      The default value of this method or {@code null} if there is no
                 */
                private LazyMethodDescription(String internalName, int modifiers, String descriptor, @MaybeNull String genericSignature, GenericTypeToken.Resolution.ForMethod signatureResolution, @MaybeNull String[] exceptionTypeInternalName, Map<Integer, Map<String, List<AnnotationToken>>> typeVariableAnnotationTokens, Map<Integer, Map<Integer, Map<String, List<AnnotationToken>>>> typeVariableBoundAnnotationTokens, Map<String, List<AnnotationToken>> returnTypeAnnotationTokens, Map<Integer, Map<String, List<AnnotationToken>>> parameterTypeAnnotationTokens, Map<Integer, Map<String, List<AnnotationToken>>> exceptionTypeAnnotationTokens, Map<String, List<AnnotationToken>> receiverTypeAnnotationTokens, List<AnnotationToken> annotationTokens, Map<Integer, List<AnnotationToken>> parameterAnnotationTokens, List<MethodToken.ParameterToken> parameterTokens, @MaybeNull AnnotationValue<?, ?> defaultValue) {
                    this.modifiers = modifiers;
                    this.internalName = internalName;
                    Type methodType = Type.getMethodType(descriptor);
                    Type returnType = methodType.getReturnType();
                    Type[] parameterType = methodType.getArgumentTypes();
                    returnTypeDescriptor = returnType.getDescriptor();
                    parameterTypeDescriptors = new ArrayList<String>(parameterType.length);
                    for (Type type : parameterType) {
                        parameterTypeDescriptors.add(type.getDescriptor());
                    }
                    this.genericSignature = genericSignature;
                    this.signatureResolution = signatureResolution;
                    if (exceptionTypeInternalName == null) {
                        exceptionTypeDescriptors = Collections.emptyList();
                    } else {
                        exceptionTypeDescriptors = new ArrayList<String>(exceptionTypeInternalName.length);
                        for (String anExceptionTypeInternalName : exceptionTypeInternalName) {
                            exceptionTypeDescriptors.add(Type.getObjectType(anExceptionTypeInternalName).getDescriptor());
                        }
                    }
                    this.typeVariableAnnotationTokens = typeVariableAnnotationTokens;
                    this.typeVariableBoundAnnotationTokens = typeVariableBoundAnnotationTokens;
                    this.returnTypeAnnotationTokens = returnTypeAnnotationTokens;
                    this.parameterTypeAnnotationTokens = parameterTypeAnnotationTokens;
                    this.exceptionTypeAnnotationTokens = exceptionTypeAnnotationTokens;
                    this.receiverTypeAnnotationTokens = receiverTypeAnnotationTokens;
                    this.annotationTokens = annotationTokens;
                    this.parameterAnnotationTokens = parameterAnnotationTokens;
                    parameterNames = new String[parameterType.length];
                    parameterModifiers = new Integer[parameterType.length];
                    if (parameterTokens.size() == parameterType.length) {
                        int index = 0;
                        for (MethodToken.ParameterToken parameterToken : parameterTokens) {
                            parameterNames[index] = parameterToken.getName();
                            parameterModifiers[index] = parameterToken.getModifiers();
                            index++;
                        }
                    }
                    this.defaultValue = defaultValue;
                }

                public Generic getReturnType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getExceptionTypes() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public ParameterList<ParameterDescription.InDefinedShape> getParameters() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getInternalName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Nonnull
                public TypeDescription getDeclaringType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int getModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public String getDescriptor() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getTypeVariables() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public AnnotationValue<?, ?> getDefaultValue() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getReceiverType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public String getGenericSignature() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A lazy list of parameter descriptions for the enclosing method description.
                 */
                private class LazyParameterList extends ParameterList.AbstractBase<ParameterDescription.InDefinedShape> {

                    public ParameterDescription.InDefinedShape get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean hasExplicitMetaData() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeList.Generic asTypeList() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy description of a parameters of the enclosing method.
                 */
                private class LazyParameterDescription extends ParameterDescription.InDefinedShape.AbstractBase {

                    /**
                     * The index of the described parameter.
                     */
                    private final int index;

                    /**
                     * Creates a new description for a given parameter of the enclosing method.
                     *
                     * @param index The index of the described parameter.
                     */
                    protected LazyParameterDescription(int index) {
                        this.index = index;
                    }

                    public MethodDescription.InDefinedShape getDeclaringMethod() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int getIndex() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean isNamed() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean hasModifiers() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getName() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int getModifiers() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Generic getType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy description of a parameterized receiver type.
                 */
                private class LazyParameterizedReceiverType extends Generic.OfParameterizedType {

                    /**
                     * The erasure of the type to be represented as a parameterized receiver type.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * Creates a new lazy parameterized receiver type of the method's declaring type.
                     */
                    protected LazyParameterizedReceiverType() {
                        this(LazyTypeDescription.this);
                    }

                    /**
                     * Creates a new lazy parameterized receiver type of the supplied receiver type.
                     *
                     * @param typeDescription The erasure of the type to be represented as a parameterized receiver type.
                     */
                    protected LazyParameterizedReceiverType(TypeDescription typeDescription) {
                        this.typeDescription = typeDescription;
                    }

                    public TypeList.Generic getTypeArguments() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @MaybeNull
                    public Generic getOwnerType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * Returns the type path for this type.
                     *
                     * @return This type's type path.
                     */
                    private String getTypePath() {
                        StringBuilder typePath = new StringBuilder();
                        for (int index = 0; index < typeDescription.getInnerClassCount(); index++) {
                            typePath = typePath.append(GenericTypeToken.INNER_CLASS_PATH);
                        }
                        return typePath.toString();
                    }

                    public TypeDescription asErasure() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A list of generic types representing the receiver type's type arguments.
                     */
                    protected class TypeArgumentList extends TypeList.Generic.AbstractBase {

                        /**
                         * The type variables of the represented receiver type.
                         */
                        private final List<? extends Generic> typeVariables;

                        /**
                         * Creates a new type argument list.
                         *
                         * @param typeVariables The type variables of the represented receiver type.
                         */
                        protected TypeArgumentList(List<? extends Generic> typeVariables) {
                            this.typeVariables = typeVariables;
                        }

                        public Generic get(int index) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public int size() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        /**
                         * Represents a type variable as a type argument with type annotations.
                         */
                        protected class AnnotatedTypeVariable extends OfTypeVariable {

                            /**
                             * The type variable's description.
                             */
                            private final Generic typeVariable;

                            /**
                             * The type variable's index.
                             */
                            private final int index;

                            /**
                             * Creates a new description of an annotated type variable as a type argument.
                             *
                             * @param typeVariable The type variable's description.
                             * @param index        The type variable's index.
                             */
                            protected AnnotatedTypeVariable(Generic typeVariable, int index) {
                                this.typeVariable = typeVariable;
                                this.index = index;
                            }

                            public TypeList.Generic getUpperBounds() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public TypeVariableSource getTypeVariableSource() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public String getSymbol() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public AnnotationList getDeclaredAnnotations() {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }
                        }
                    }
                }

                /**
                 * A lazy description of a non-generic receiver type.
                 */
                protected class LazyNonGenericReceiverType extends Generic.OfNonGenericType {

                    /**
                     * The type description of the non-generic receiver type.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * Creates a new non-generic receiver type of the method's declaring type.
                     */
                    protected LazyNonGenericReceiverType() {
                        this(LazyTypeDescription.this);
                    }

                    /**
                     * Creates a new non-generic receiver type of the supplied type.
                     *
                     * @param typeDescription The type to represent as a non-generic receiver type.
                     */
                    protected LazyNonGenericReceiverType(TypeDescription typeDescription) {
                        this.typeDescription = typeDescription;
                    }

                    @MaybeNull
                    public Generic getOwnerType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @MaybeNull
                    public Generic getComponentType() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeDescription asErasure() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A lazy description of a record component.
             */
            private class LazyRecordComponentDescription extends RecordComponentDescription.InDefinedShape.AbstractBase {

                /**
                 * The record component's name.
                 */
                private final String name;

                /**
                 * The record component's descriptor.
                 */
                private final String descriptor;

                /**
                 * The record component's generic signature or {@code null} if the record component is non-generic.
                 */
                @MaybeNull
                private final String genericSignature;

                /**
                 * The record component's signature resolution.
                 */
                private final GenericTypeToken.Resolution.ForRecordComponent signatureResolution;

                /**
                 * A mapping of the record component's type annotations.
                 */
                private final Map<String, List<AnnotationToken>> typeAnnotationTokens;

                /**
                 * A list of the record components annotations.
                 */
                private final List<AnnotationToken> annotationTokens;

                /**
                 * Creates a new lazy description of a record component.
                 *
                 * @param name                 The record component's name.
                 * @param descriptor           The record component's descriptor.
                 * @param genericSignature     The record component's generic signature or {@code null} if the record component is non-generic.
                 * @param signatureResolution  The record component's signature resolution.
                 * @param typeAnnotationTokens A mapping of the record component's type annotations.
                 * @param annotationTokens     A list of the record components annotations.
                 */
                private LazyRecordComponentDescription(String name, String descriptor, @MaybeNull String genericSignature, GenericTypeToken.Resolution.ForRecordComponent signatureResolution, Map<String, List<AnnotationToken>> typeAnnotationTokens, List<AnnotationToken> annotationTokens) {
                    this.name = name;
                    this.descriptor = descriptor;
                    this.genericSignature = genericSignature;
                    this.signatureResolution = signatureResolution;
                    this.typeAnnotationTokens = typeAnnotationTokens;
                    this.annotationTokens = annotationTokens;
                }

                public Generic getType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Nonnull
                public TypeDescription getDeclaringType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getActualName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                @MaybeNull
                public String getGenericSignature() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A type extractor reads a class file and collects data that is relevant to create a type description.
         */
        protected class TypeExtractor extends ClassVisitor {

            /**
             * The index of a super class's type annotations.
             */
            private static final int SUPER_CLASS_INDEX = -1;

            /**
             * A mask that cuts off pseudo flags beyond the second byte that are inserted by ASM.
             */
            private static final int REAL_MODIFIER_MASK = 0xFFFF;

            /**
             * A mapping of the super types' type annotation tokens by their indices.
             */
            private final Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> superTypeAnnotationTokens;

            /**
             * A mapping of the type variables' type annotation tokens by their indices.
             */
            private final Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> typeVariableAnnotationTokens;

            /**
             * A mapping of the type variables' bounds' type annotation tokens by their indices and each variables index.
             */
            private final Map<Integer, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>> typeVariableBoundsAnnotationTokens;

            /**
             * A list of annotation tokens describing annotations that are found on the visited type.
             */
            private final List<LazyTypeDescription.AnnotationToken> annotationTokens;

            /**
             * A token that describes module information or {@code null} if no such information is available.
             */
            @MaybeNull
            private LazyTypeDescription.ModuleToken moduleToken;

            /**
             * A list of field tokens describing fields that are found on the visited type.
             */
            private final List<LazyTypeDescription.FieldToken> fieldTokens;

            /**
             * A list of method tokens describing annotations that are found on the visited type.
             */
            private final List<LazyTypeDescription.MethodToken> methodTokens;

            /**
             * A list of record component tokens that are found on the visited type.
             */
            private final List<LazyTypeDescription.RecordComponentToken> recordComponentTokens;

            /**
             * The actual modifiers found for this type.
             */
            private int actualModifiers;

            /**
             * The modifiers found for this type.
             */
            private int modifiers;

            /**
             * The internal name found for this type.
             */
            @MaybeNull
            private String internalName;

            /**
             * The internal name of the super type found for this type or {@code null} if no such type exists.
             */
            @MaybeNull
            private String superClassName;

            /**
             * The generic signature of the type or {@code null} if it is not generic.
             */
            @MaybeNull
            private String genericSignature;

            /**
             * A list of internal names of interfaces implemented by this type or {@code null} if no interfaces
             * are implemented.
             */
            @MaybeNull
            private String[] interfaceName;

            /**
             * {@code true} if this type was found to represent an anonymous type.
             */
            private boolean anonymousType;

            /**
             * The nest host that was found in the class file or {@code null} if no nest host was specified.
             */
            @MaybeNull
            private String nestHost;

            /**
             * A list of nest members that were found in the class file.
             */
            private final List<String> nestMembers;

            /**
             * The declaration context found for this type.
             */
            private LazyTypeDescription.TypeContainment typeContainment;

            /**
             * The binary name of this type's declaring type or {@code null} if no such type exists.
             */
            @MaybeNull
            private String declaringTypeName;

            /**
             * A list of descriptors representing the types that are declared by the parsed type.
             */
            private final List<String> declaredTypes;

            /**
             * A list of internal names of permitted subclasses.
             */
            private final List<String> permittedSubclasses;

            /**
             * The discovered class file version or {@code null} if no version was yet discovered.
             */
            @MaybeNull
            private ClassFileVersion classFileVersion;

            /**
             * Creates a new type extractor.
             */
            protected TypeExtractor() {
                super(OpenedClassReader.ASM_API);
                superTypeAnnotationTokens = new HashMap<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>();
                typeVariableAnnotationTokens = new HashMap<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>();
                typeVariableBoundsAnnotationTokens = new HashMap<Integer, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>>();
                annotationTokens = new ArrayList<LazyTypeDescription.AnnotationToken>();
                fieldTokens = new ArrayList<LazyTypeDescription.FieldToken>();
                methodTokens = new ArrayList<LazyTypeDescription.MethodToken>();
                recordComponentTokens = new ArrayList<LazyTypeDescription.RecordComponentToken>();
                anonymousType = false;
                typeContainment = LazyTypeDescription.TypeContainment.SelfContained.INSTANCE;
                nestMembers = new ArrayList<String>();
                declaredTypes = new ArrayList<String>();
                permittedSubclasses = new ArrayList<String>();
            }

            @Override
            @SuppressFBWarnings(value = "EI_EXPOSE_REP2", justification = "The array is not modified by class contract.")
            public void visit(int classFileVersion, int modifiers, String internalName, @MaybeNull String genericSignature, @MaybeNull String superClassName, @MaybeNull String[] interfaceName) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitOuterClass(@MaybeNull String typeName, @MaybeNull String methodName, String methodDescriptor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitInnerClass(String internalName, @MaybeNull String outerName, @MaybeNull String innerName, int modifiers) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public AnnotationVisitor visitTypeAnnotation(int rawTypeReference, @MaybeNull TypePath typePath, String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public FieldVisitor visitField(int modifiers, String internalName, String descriptor, @MaybeNull String genericSignature, @MaybeNull Object value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public MethodVisitor visitMethod(int modifiers, String internalName, String descriptor, @MaybeNull String genericSignature, @MaybeNull String[] exceptionName) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public ModuleVisitor visitModule(String name, int access, @MaybeNull String version) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitNestHost(String nestHost) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitNestMember(String nestMember) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public RecordComponentVisitor visitRecordComponent(String name, String descriptor, @MaybeNull String signature) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitPermittedSubclass(String permittedSubclass) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected TypeDescription toTypeDescription() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An annotation extractor reads an annotation found in a class field and collects data that
             * is relevant to creating a related annotation description.
             */
            protected class AnnotationExtractor extends AnnotationVisitor {

                /**
                 * The annotation registrant to register found annotation values on.
                 */
                private final AnnotationRegistrant annotationRegistrant;

                /**
                 * A locator for the component type of any found annotation value.
                 */
                private final ComponentTypeLocator componentTypeLocator;

                /**
                 * Creates a new annotation extractor for a byte code element without an index.
                 *
                 * @param descriptor           The annotation descriptor.
                 * @param annotationTokens     The collection for storing any discovered annotation tokens.
                 * @param componentTypeLocator The component type locator to use.
                 */
                protected AnnotationExtractor(String descriptor, List<LazyTypeDescription.AnnotationToken> annotationTokens, ComponentTypeLocator componentTypeLocator) {
                    this(new AnnotationRegistrant.ForByteCodeElement(descriptor, annotationTokens), componentTypeLocator);
                }

                /**
                 * Creates a new annotation extractor for a byte code element with an index.
                 *
                 * @param descriptor           The annotation descriptor.
                 * @param index                The index of the element for which the annotations are collected.
                 * @param annotationTokens     The collection for storing any discovered annotation tokens.
                 * @param componentTypeLocator The component type locator to use.
                 */
                protected AnnotationExtractor(String descriptor, int index, Map<Integer, List<LazyTypeDescription.AnnotationToken>> annotationTokens, ComponentTypeLocator componentTypeLocator) {
                    this(new AnnotationRegistrant.ForByteCodeElement.WithIndex(descriptor, index, annotationTokens), componentTypeLocator);
                }

                /**
                 * Creates a new annotation extractor.
                 *
                 * @param annotationRegistrant The annotation registrant to register found annotation values on.
                 * @param componentTypeLocator A locator for the component type of any found annotation value.
                 */
                protected AnnotationExtractor(AnnotationRegistrant annotationRegistrant, ComponentTypeLocator componentTypeLocator) {
                    super(OpenedClassReader.ASM_API);
                    this.annotationRegistrant = annotationRegistrant;
                    this.componentTypeLocator = componentTypeLocator;
                }

                @Override
                public void visit(String name, Object value) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitEnum(String name, String descriptor, String value) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public AnnotationVisitor visitAnnotation(String name, String descriptor) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public AnnotationVisitor visitArray(String name) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitEnd() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * An annotation registrant for registering values of an array.
                 */
                protected class ArrayLookup implements AnnotationRegistrant {

                    /**
                     * The name of the annotation property the collected array is representing.
                     */
                    private final String name;

                    /**
                     * A lazy reference to resolve the component type of the collected array.
                     */
                    private final ComponentTypeReference componentTypeReference;

                    /**
                     * A list of all annotation values that are found on this array.
                     */
                    private final List<AnnotationValue<?, ?>> values;

                    /**
                     * Creates a new annotation registrant for an array lookup.
                     *
                     * @param name                   The name of the annotation property the collected array is representing.
                     * @param componentTypeReference A lazy reference to resolve the component type of the collected array.
                     */
                    private ArrayLookup(String name, ComponentTypeReference componentTypeReference) {
                        this.name = name;
                        this.componentTypeReference = componentTypeReference;
                        values = new ArrayList<AnnotationValue<?, ?>>();
                    }

                    public void register(String ignored, AnnotationValue<?, ?> annotationValue) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onComplete() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * An annotation registrant for registering the values on an array that is itself an annotation property.
                 */
                protected class AnnotationLookup implements AnnotationRegistrant {

                    /**
                     * The descriptor of the original annotation for which the annotation values are looked up.
                     */
                    private final String descriptor;

                    /**
                     * The name of the original annotation for which the annotation values are looked up.
                     */
                    private final String name;

                    /**
                     * This annotation's values mapped by their attribute name.
                     */
                    private final Map<String, AnnotationValue<?, ?>> values;

                    /**
                     * Creates a new annotation registrant for a recursive annotation lookup.
                     *
                     * @param descriptor The descriptor of the original annotation for which the annotation values are looked up.
                     * @param name       The name of the original annotation for which the annotation values are looked up.
                     */
                    protected AnnotationLookup(String descriptor, String name) {
                        this.descriptor = descriptor;
                        this.name = name;
                        values = new HashMap<String, AnnotationValue<?, ?>>();
                    }

                    public void register(String name, AnnotationValue<?, ?> annotationValue) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public void onComplete() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * An extractor for collecting module data.
             */
            protected class ModuleExtractor extends ModuleVisitor {

                /**
                 * The name of the module.
                 */
                private final String name;

                /**
                 * The modifiers of the module.
                 */
                private final int modifiers;

                /**
                 * The module version or {@code null} if no version was specified.
                 */
                @MaybeNull
                private final String version;

                /**
                 * The module's main class or {@code null} if no main class was specified.
                 */
                @MaybeNull
                private String mainClass;

                /**
                 * The module's packages.
                 */
                private final Set<String> packages = new LinkedHashSet<String>();

                /**
                 * The modules that this module requires.
                 */
                private final Map<String, ModuleDescription.Requires> requires = new LinkedHashMap<String, ModuleDescription.Requires>();

                /**
                 * The packages that this module exports.
                 */
                private final Map<String, ModuleDescription.Exports> exports = new LinkedHashMap<String, ModuleDescription.Exports>();

                /**
                 * The package that this module opens.
                 */
                private final Map<String, ModuleDescription.Opens> opens = new LinkedHashMap<String, ModuleDescription.Opens>();

                /**
                 * The services that this module uses.
                 */
                private final Set<String> uses = new LinkedHashSet<String>();

                /**
                 * The services that this module provides.
                 */
                private final Map<String, ModuleDescription.Provides> provides = new LinkedHashMap<String, ModuleDescription.Provides>();

                /**
                 * Creates a new module token.
                 *
                 * @param name      The name of the module.
                 * @param modifiers The modifiers of the module.
                 * @param version   The module version or {@code null} if no version was specified.
                 */
                protected ModuleExtractor(String name, int modifiers, @MaybeNull String version) {
                    super(OpenedClassReader.ASM_API);
                    this.name = name;
                    this.modifiers = modifiers;
                    this.version = version;
                }

                @Override
                public void visitMainClass(String mainClass) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitPackage(String aPackage) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitRequire(String module, int modifiers, @MaybeNull String version) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitExport(String aPackage, int modifiers, @MaybeNull String... modules) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitOpen(String aPackage, int modifiers, @MaybeNull String... modules) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitUse(String service) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitProvide(String service, String... providers) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitEnd() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A field extractor reads a field within a class file and collects data that is relevant
             * to creating a related field description.
             */
            protected class FieldExtractor extends FieldVisitor {

                /**
                 * The modifiers found on the field.
                 */
                private final int modifiers;

                /**
                 * The name of the field.
                 */
                private final String internalName;

                /**
                 * The descriptor of the field type.
                 */
                private final String descriptor;

                /**
                 * The generic signature of the field or {@code null} if it is not generic.
                 */
                @MaybeNull
                private final String genericSignature;

                /**
                 * A mapping of the field type's type annotations.
                 */
                private final Map<String, List<LazyTypeDescription.AnnotationToken>> typeAnnotationTokens;

                /**
                 * A list of annotation tokens found for this field.
                 */
                private final List<LazyTypeDescription.AnnotationToken> annotationTokens;

                /**
                 * Creates a new field extractor.
                 *
                 * @param modifiers        The modifiers found for this field.
                 * @param internalName     The name of the field.
                 * @param descriptor       The descriptor of the field type.
                 * @param genericSignature The generic signature of the field or {@code null} if it is not generic.
                 */
                protected FieldExtractor(int modifiers, String internalName, String descriptor, @MaybeNull String genericSignature) {
                    super(OpenedClassReader.ASM_API);
                    this.modifiers = modifiers;
                    this.internalName = internalName;
                    this.descriptor = descriptor;
                    this.genericSignature = genericSignature;
                    typeAnnotationTokens = new HashMap<String, List<LazyTypeDescription.AnnotationToken>>();
                    annotationTokens = new ArrayList<LazyTypeDescription.AnnotationToken>();
                }

                @Override
                @MaybeNull
                public AnnotationVisitor visitTypeAnnotation(int rawTypeReference, @MaybeNull TypePath typePath, String descriptor, boolean visible) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitEnd() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A method extractor reads a method within a class file and collects data that is relevant
             * to creating a related method description.
             */
            protected class MethodExtractor extends MethodVisitor implements AnnotationRegistrant {

                /**
                 * The modifiers found for this method.
                 */
                private final int modifiers;

                /**
                 * The internal name found for this method.
                 */
                private final String internalName;

                /**
                 * The descriptor found for this method.
                 */
                private final String descriptor;

                /**
                 * The generic signature of the method or {@code null} if it is not generic.
                 */
                @MaybeNull
                private final String genericSignature;

                /**
                 * An array of internal names of the exceptions of the found method
                 * or {@code null} if there are no such exceptions.
                 */
                @MaybeNull
                private final String[] exceptionName;

                /**
                 * A mapping of the method's type variables' type annotations by their indices.
                 */
                private final Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> typeVariableAnnotationTokens;

                /**
                 * A mapping of the method's type variables' bounds' type annotations by their indices and each variable's index.
                 */
                private final Map<Integer, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>> typeVariableBoundAnnotationTokens;

                /**
                 * A mapping of the method's return type's type annotations.
                 */
                private final Map<String, List<LazyTypeDescription.AnnotationToken>> returnTypeAnnotationTokens;

                /**
                 * A mapping of the parameters' type annotations by their indices.
                 */
                private final Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> parameterTypeAnnotationTokens;

                /**
                 * A mapping of the exception types' type annotations by their indices.
                 */
                private final Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>> exceptionTypeAnnotationTokens;

                /**
                 * A mapping of the receiver type's type annotations.
                 */
                private final Map<String, List<LazyTypeDescription.AnnotationToken>> receiverTypeAnnotationTokens;

                /**
                 * A list of annotation tokens declared on the found method.
                 */
                private final List<LazyTypeDescription.AnnotationToken> annotationTokens;

                /**
                 * A mapping of parameter indices to annotation tokens found for the parameters at these indices.
                 */
                private final Map<Integer, List<LazyTypeDescription.AnnotationToken>> parameterAnnotationTokens;

                /**
                 * A list of tokens representing meta information of a parameter as it is available for method's
                 * that are compiled in the Java 8 version format.
                 */
                private final List<LazyTypeDescription.MethodToken.ParameterToken> parameterTokens;

                /**
                 * A bag of parameter meta information representing debugging information which allows to extract
                 * a method's parameter names.
                 */
                private final ParameterBag legacyParameterBag;

                /**
                 * The first label that is found in the method's body, if any, denoting the start of the method.
                 * This label can be used to identify names of local variables that describe the method's parameters.
                 */
                @MaybeNull
                private Label firstLabel;

                /**
                 * A shift index for visible parameters that indicates a deviation of the actual parameter index.
                 */
                private int visibleParameterShift;

                /**
                 * A shift index for invisible parameters that indicates a deviation of the actual parameter index.
                 */
                private int invisibleParameterShift;

                /**
                 * The default value of the found method or {@code null} if no such value exists.
                 */
                @MaybeNull
                private AnnotationValue<?, ?> defaultValue;

                /**
                 * Creates a method extractor.
                 *
                 * @param modifiers        The modifiers found for this method.
                 * @param internalName     The internal name found for this method.
                 * @param descriptor       The descriptor found for this method.
                 * @param genericSignature The generic signature of the method or {@code null} if it is not generic.
                 * @param exceptionName    An array of internal names of the exceptions of the found method
                 *                         or {@code null} if there are no such exceptions.
                 */
                protected MethodExtractor(int modifiers, String internalName, String descriptor, @MaybeNull String genericSignature, @MaybeNull String[] exceptionName) {
                    super(OpenedClassReader.ASM_API);
                    this.modifiers = modifiers;
                    this.internalName = internalName;
                    this.descriptor = descriptor;
                    this.genericSignature = genericSignature;
                    this.exceptionName = exceptionName;
                    typeVariableAnnotationTokens = new HashMap<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>();
                    typeVariableBoundAnnotationTokens = new HashMap<Integer, Map<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>>();
                    returnTypeAnnotationTokens = new HashMap<String, List<LazyTypeDescription.AnnotationToken>>();
                    parameterTypeAnnotationTokens = new HashMap<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>();
                    exceptionTypeAnnotationTokens = new HashMap<Integer, Map<String, List<LazyTypeDescription.AnnotationToken>>>();
                    receiverTypeAnnotationTokens = new HashMap<String, List<LazyTypeDescription.AnnotationToken>>();
                    annotationTokens = new ArrayList<LazyTypeDescription.AnnotationToken>();
                    parameterAnnotationTokens = new HashMap<Integer, List<LazyTypeDescription.AnnotationToken>>();
                    parameterTokens = new ArrayList<LazyTypeDescription.MethodToken.ParameterToken>();
                    legacyParameterBag = new ParameterBag(Type.getMethodType(descriptor).getArgumentTypes());
                }

                @Override
                @MaybeNull
                public AnnotationVisitor visitTypeAnnotation(int rawTypeReference, TypePath typePath, String descriptor, boolean visible) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitAnnotableParameterCount(int count, boolean visible) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public AnnotationVisitor visitParameterAnnotation(int index, String descriptor, boolean visible) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitLabel(Label label) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitLocalVariable(String name, String descriptor, String signature, Label start, Label end, int offset) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitParameter(@MaybeNull String name, int modifiers) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public AnnotationVisitor visitAnnotationDefault() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void register(String ignored, AnnotationValue<?, ?> annotationValue) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void onComplete() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitEnd() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A record component extractor reads a record component's information within a class file.
             */
            protected class RecordComponentExtractor extends RecordComponentVisitor {

                /**
                 * The record component's name.
                 */
                private final String name;

                /**
                 * The record component's descriptor.
                 */
                private final String descriptor;

                /**
                 * The record component's generic signature.
                 */
                @MaybeNull
                private final String genericSignature;

                /**
                 * A mapping of the record component's type annotations.
                 */
                private final Map<String, List<LazyTypeDescription.AnnotationToken>> typeAnnotationTokens;

                /**
                 * A list of the record component's annotations.
                 */
                private final List<LazyTypeDescription.AnnotationToken> annotationTokens;

                /**
                 * Creates a new record component extractor.
                 *
                 * @param name             The record component's name.
                 * @param descriptor       The record component's descriptor.
                 * @param genericSignature The record component's generic signature.
                 */
                protected RecordComponentExtractor(String name, String descriptor, @MaybeNull String genericSignature) {
                    super(OpenedClassReader.ASM_API);
                    this.name = name;
                    this.descriptor = descriptor;
                    this.genericSignature = genericSignature;
                    typeAnnotationTokens = new HashMap<String, List<LazyTypeDescription.AnnotationToken>>();
                    annotationTokens = new ArrayList<LazyTypeDescription.AnnotationToken>();
                }

                @Override
                public AnnotationVisitor visitTypeAnnotation(int rawTypeReference, TypePath typePath, String descriptor, boolean visible) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public void visitEnd() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * A lazy facade of a type pool that delegates any lookups to another type pool only if another value than the type's name is looked up.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class LazyFacade extends AbstractBase {

        /**
         * The type pool to delegate to.
         */
        private final TypePool typePool;

        /**
         * Creates a lazy facade for a type pool.
         *
         * @param typePool The type pool to delegate to.
         */
        public LazyFacade(TypePool typePool) {
            super(CacheProvider.NoOp.INSTANCE);
            this.typePool = typePool;
        }

        @Override
        protected Resolution doDescribe(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void clear() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * The lazy resolution for a lazy facade for a type pool.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected static class LazyResolution implements Resolution {

            /**
             * The type pool to delegate to.
             */
            private final TypePool typePool;

            /**
             * The name of the type that is represented by this resolution.
             */
            private final String name;

            /**
             * Creates a lazy resolution for a lazy facade for a type pool.
             *
             * @param typePool The type pool to delegate to.
             * @param name     The name of the type that is represented by this resolution.
             */
            protected LazyResolution(TypePool typePool, String name) {
                this.typePool = typePool;
                this.name = name;
            }

            public boolean isResolved() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A description of a type that delegates to another type pool once a property that is not the name is resolved.
         */
        protected static class LazyTypeDescription extends TypeDescription.AbstractBase.OfSimpleType.WithDelegation {

            /**
             * The type pool to delegate to.
             */
            private final TypePool typePool;

            /**
             * The name of the type that is represented by this resolution.
             */
            private final String name;

            /**
             * Creates a new lazy type resolution.
             *
             * @param typePool The type pool to delegate to.
             * @param name     The name of the type.
             */
            protected LazyTypeDescription(TypePool typePool, String name) {
                this.typePool = typePool;
                this.name = name;
            }

            public String getName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @CachedReturnPlugin.Enhance("delegate")
            protected TypeDescription delegate() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A type pool that attempts to load a class.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class ClassLoading extends AbstractBase.Hierarchical {

        /**
         * The class loader to query.
         */
        @MaybeNull
        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
        private final ClassLoader classLoader;

        /**
         * Creates a class loadings type pool.
         *
         * @param cacheProvider The cache provider to use.
         * @param parent        The parent type pool.
         * @param classLoader   The class loader to use for locating files.
         */
        public ClassLoading(CacheProvider cacheProvider, TypePool parent, @MaybeNull ClassLoader classLoader) {
            super(cacheProvider, parent);
            this.classLoader = classLoader;
        }

        public static TypePool of(@MaybeNull ClassLoader classLoader) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypePool of(@MaybeNull ClassLoader classLoader, TypePool parent) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypePool ofSystemLoader() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypePool ofPlatformLoader() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypePool ofBootLoader() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        protected Resolution doDescribe(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A type pool that supplies explicitly known type descriptions.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Explicit extends AbstractBase.Hierarchical {

        /**
         * A mapping from type names to type descriptions of that name.
         */
        private final Map<String, TypeDescription> types;

        /**
         * Creates a new explicit type pool without a parent.
         *
         * @param types A mapping from type names to type descriptions of that name.
         */
        public Explicit(Map<String, TypeDescription> types) {
            this(Empty.INSTANCE, types);
        }

        /**
         * Creates a new explicit type pool.
         *
         * @param parent The parent type pool.
         * @param types  A mapping from type names to type descriptions of that name.
         */
        public Explicit(TypePool parent, Map<String, TypeDescription> types) {
            super(CacheProvider.NoOp.INSTANCE, parent);
            this.types = types;
        }

        public static TypePool wrap(TypeDescription instrumentedType, List<? extends DynamicType> auxiliaryTypes, TypePool typePool) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        protected Resolution doDescribe(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
