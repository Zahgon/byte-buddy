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
package net.bytebuddy.description.annotation;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.AccessControllerPlugin;
import net.bytebuddy.build.CachedReturnPlugin;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.enumeration.EnumerationDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.utility.nullability.AlwaysNull;
import net.bytebuddy.utility.nullability.MaybeNull;
import net.bytebuddy.utility.privilege.SetAccessibleAction;
import java.lang.annotation.Annotation;
import java.lang.annotation.AnnotationTypeMismatchException;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.IncompleteAnnotationException;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.security.PrivilegedAction;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import static net.bytebuddy.matcher.ElementMatchers.isPublic;
import static net.bytebuddy.matcher.ElementMatchers.isStatic;
import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.not;
import static net.bytebuddy.matcher.ElementMatchers.takesArguments;

/**
 * An annotation description describes {@link java.lang.annotation.Annotation} meta data of a class without this class
 * being required to be loaded. All values of an annotation are therefore represented in unloaded state:
 * <ul>
 * <li>{@link java.lang.Class} instances are represented as {@link TypeDescription}s.</li>
 * <li>{@link java.lang.Enum} instances are represented as
 * {@link net.bytebuddy.description.enumeration.EnumerationDescription}s.</li>
 * <li>{@link java.lang.annotation.Annotation}s are described as
 * {@link AnnotationDescription}s.</li>
 * <li>All primitive types are represented as their wrapper types.</li>
 * </ul>
 * An annotation can however be loaded in order to access unwrapped values. This will cause a loading of the classes
 * of these values.
 */
public interface AnnotationDescription {

    /**
     * Indicates a nonexistent annotation in a type-safe manner.
     */
    @AlwaysNull
    AnnotationDescription.Loadable<?> UNDEFINED = null;

    /**
     * Returns a value of this annotation.
     *
     * @param property The name of the property being accessed.
     * @return The value for the supplied property.
     */
    AnnotationValue<?, ?> getValue(String property);

    /**
     * Returns a value of this annotation.
     *
     * @param property The property being accessed.
     * @return The value for the supplied property.
     */
    AnnotationValue<?, ?> getValue(MethodDescription.InDefinedShape property);

    /**
     * Returns a description of the annotation type of this annotation.
     *
     * @return A description of the annotation type of this annotation.
     */
    TypeDescription getAnnotationType();

    /**
     * Links this annotation description to a given annotation type such that it can be loaded. This does not cause
     * the values of this annotation to be loaded.
     *
     * @param annotationType The loaded annotation type of this annotation description.
     * @param <T>            The type of the annotation.
     * @return A loadable version of this annotation description.
     */
    <T extends Annotation> Loadable<T> prepare(Class<T> annotationType);

    /**
     * Returns this annotation's retention policy.
     *
     * @return This annotation's retention policy.
     */
    RetentionPolicy getRetention();

    /**
     * Returns a set of all {@link ElementType}s that can declare this annotation.
     *
     * @return A set of all element types that can declare this annotation.
     */
    Set<ElementType> getElementTypes();

    /**
     * Checks if this annotation is supported on the supplied element type.
     *
     * @param elementType The element type to check.
     * @return {@code true} if the supplied element type is supported by this annotation.
     */
    boolean isSupportedOn(ElementType elementType);

    /**
     * Checks if this annotation is supported on the supplied element type.
     *
     * @param elementType The element type to check.
     * @return {@code true} if the supplied element type is supported by this annotation.
     */
    boolean isSupportedOn(String elementType);

    /**
     * Checks if this annotation is inherited.
     *
     * @return {@code true} if this annotation is inherited.
     * @see Inherited
     */
    boolean isInherited();

    /**
     * Checks if this annotation is documented.
     *
     * @return {@code true} if this annotation is documented.
     * @see Documented
     */
    boolean isDocumented();

    /**
     * An annotation description that is linked to a given loaded annotation type which allows its representation
     * as a fully loaded instance.
     *
     * @param <S> The annotation type.
     */
    interface Loadable<S extends Annotation> extends AnnotationDescription {

        /**
         * Loads this annotation description. This causes all classes referenced by the annotation value to be loaded.
         * Without specifying a class loader, the annotation's class loader which was used to prepare this instance
         * is used.
         *
         * @return A loaded version of this annotation description.
         */
        S load();
    }

    /**
     * A rendering dispatcher is responsible for resolving annotation descriptions to {@link String} representations.
     */
    enum RenderingDispatcher {

        /**
         * A rendering dispatcher for any VM previous to Java 14.
         */
        LEGACY_VM,
        /**
         * A rendering dispatcher for Java 14 until Java 18.
         */
        JAVA_14_CAPABLE_VM {

            @Override
            public void appendPrefix(StringBuilder toString, String key, int count) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A rendering dispatcher for Java 19 onward.
         */
        JAVA_19_CAPABLE_VM {

            @Override
            public void appendPrefix(StringBuilder toString, String key, int count) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void appendType(StringBuilder toString, TypeDescription typeDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        /**
         * The rendering dispatcher for the current VM.
         */
        public static final RenderingDispatcher CURRENT;

        /*
         * Initializes the rendering dispatcher.
         */
        static {
            ClassFileVersion classFileVersion = ClassFileVersion.ofThisVm(ClassFileVersion.JAVA_V5);
            if (classFileVersion.isAtLeast(ClassFileVersion.JAVA_V19)) {
                CURRENT = RenderingDispatcher.JAVA_19_CAPABLE_VM;
            } else if (classFileVersion.isAtLeast(ClassFileVersion.JAVA_V14)) {
                CURRENT = RenderingDispatcher.JAVA_14_CAPABLE_VM;
            } else {
                CURRENT = RenderingDispatcher.LEGACY_VM;
            }
        }

        public void appendPrefix(StringBuilder toString, String key, int count) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public void appendType(StringBuilder toString, TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * An {@link java.lang.reflect.InvocationHandler} for implementing annotations.
     *
     * @param <T> The type of the handled annotation.
     */
    class AnnotationInvocationHandler<T extends Annotation> implements InvocationHandler {

        /**
         * The name of the {@link Object#hashCode()} method.
         */
        private static final String HASH_CODE = "hashCode";

        /**
         * The name of the {@link Object#equals(Object)} method.
         */
        private static final String EQUALS = "equals";

        /**
         * The name of the {@link Object#toString()} method.
         */
        private static final String TO_STRING = "toString";

        /**
         * The name of the {@link Annotation#annotationType()} method.
         */
        private static final String ANNOTATION_TYPE = "annotationType";

        /**
         * An empty array that can be used to indicate no arguments to avoid an allocation on a reflective call.
         */
        private static final Object[] NO_ARGUMENT = new Object[0];

        /**
         * The loaded annotation type.
         */
        private final Class<? extends Annotation> annotationType;

        /**
         * A sorted list of values of this annotation.
         */
        private final LinkedHashMap<Method, AnnotationValue.Loaded<?>> values;

        /**
         * Creates a new invocation handler.
         *
         * @param annotationType The loaded annotation type.
         * @param values         A sorted list of values of this annotation.
         */
        protected AnnotationInvocationHandler(Class<T> annotationType, LinkedHashMap<Method, AnnotationValue.Loaded<?>> values) {
            this.annotationType = annotationType;
            this.values = values;
        }

        @SuppressWarnings("unchecked")
        public static <S extends Annotation> S of(@MaybeNull ClassLoader classLoader, Class<S> annotationType, Map<String, ? extends AnnotationValue<?, ?>> values) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Object invoke(Object proxy, Method method, @MaybeNull Object[] argument) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected String toStringRepresentation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Returns the hash code of the represented annotation.
         *
         * @return The hash code of the represented annotation.
         */
        private int hashCodeRepresentation() {
            int hashCode = 0;
            for (Map.Entry<Method, AnnotationValue.Loaded<?>> entry : values.entrySet()) {
                if (!entry.getValue().getState().isDefined()) {
                    continue;
                }
                hashCode += (127 * entry.getKey().getName().hashCode()) ^ entry.getValue().hashCode();
            }
            return hashCode;
        }

        /**
         * Checks if another instance is equal to this instance.
         *
         * @param self  The annotation proxy instance.
         * @param other The instance to be examined for equality to the represented instance.
         * @return {@code true} if the given instance is equal to the represented instance.
         */
        private boolean equalsRepresentation(Object self, Object other) {
            if (self == other) {
                return true;
            } else if (!annotationType.isInstance(other)) {
                return false;
            } else if (Proxy.isProxyClass(other.getClass())) {
                InvocationHandler invocationHandler = Proxy.getInvocationHandler(other);
                if (invocationHandler instanceof AnnotationInvocationHandler) {
                    return invocationHandler.equals(this);
                }
            }
            try {
                for (Map.Entry<Method, AnnotationValue.Loaded<?>> entry : values.entrySet()) {
                    try {
                        if (!entry.getValue().represents(entry.getKey().invoke(other, NO_ARGUMENT))) {
                            return false;
                        }
                    } catch (RuntimeException exception) {
                        // Incomplete annotations are not equal to one another.
                        return false;
                    }
                }
                return true;
            } catch (InvocationTargetException ignored) {
                return false;
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("Could not access annotation property", exception);
            }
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
    }

    /**
     * An adapter implementation of an annotation.
     */
    abstract class AbstractBase implements AnnotationDescription {

        /**
         * An array containing all element types that are a legal annotation target when such a target
         * is not specified explicitly.
         */
        private static final Set<ElementType> DEFAULT_TARGET;

        /**
         * A description of the {@link Retention#value()} method.
         */
        private static final MethodDescription.InDefinedShape RETENTION_VALUE;

        /**
         * A description of the {@link Target#value()} method.
         */
        private static final MethodDescription.InDefinedShape TARGET_VALUE;

        /*
         * Resolves common annotation properties.
         */
        static {
            DEFAULT_TARGET = new HashSet<ElementType>();
            for (ElementType elementType : ElementType.values()) {
                if (!elementType.name().equals("TYPE_PARAMETER")) {
                    DEFAULT_TARGET.add(elementType);
                }
            }
            RETENTION_VALUE = TypeDescription.ForLoadedType.of(Retention.class).getDeclaredMethods().filter(named("value")).getOnly();
            TARGET_VALUE = TypeDescription.ForLoadedType.of(Target.class).getDeclaredMethods().filter(named("value")).getOnly();
        }

        public AnnotationValue<?, ?> getValue(String property) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public RetentionPolicy getRetention() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Set<ElementType> getElementTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isSupportedOn(ElementType elementType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isSupportedOn(String elementType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInherited() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isDocumented() {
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
    }

    /**
     * A description of an already loaded annotation.
     *
     * @param <S> The type of the annotation.
     */
    class ForLoadedAnnotation<S extends Annotation> extends AbstractBase implements Loadable<S> {

        /**
         * An empty array that can be used to indicate no arguments to avoid an allocation on a reflective call.
         */
        private static final Object[] NO_ARGUMENT = new Object[0];

        /**
         * The represented annotation value.
         */
        private final S annotation;

        /**
         * The annotation's loaded type which might be loaded by a different class loader than the value's
         * annotation type but must be structurally equal to it.
         */
        private final Class<S> annotationType;

        /**
         * Creates a new annotation description for a loaded annotation.
         *
         * @param annotation The annotation to represent.
         */
        @SuppressWarnings("unchecked")
        protected ForLoadedAnnotation(S annotation) {
            this(annotation, (Class<S>) annotation.annotationType());
        }

        /**
         * Creates a new annotation description for a loaded annotation.
         *
         * @param annotation     The annotation to represent.
         * @param annotationType The annotation's loaded type which might be loaded by a different class loader than the value's
         *                       annotation type but must be structurally equal to it.
         */
        private ForLoadedAnnotation(S annotation, Class<S> annotationType) {
            this.annotation = annotation;
            this.annotationType = annotationType;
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

        public static <U extends Annotation> Loadable<U> of(U annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public S load() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Extracts the annotation values of an annotation into a property map.
         *
         * @param annotation The annotation to convert.
         * @return A mapping of property names to their annotation value.
         */
        @SuppressWarnings("rawtypes")
        private static Map<String, AnnotationValue<?, ?>> asValue(Annotation annotation) {
            Map<String, AnnotationValue<?, ?>> annotationValues = new HashMap<String, AnnotationValue<?, ?>>();
            for (Method property : annotation.annotationType().getDeclaredMethods()) {
                try {
                    annotationValues.put(property.getName(), asValue(property.invoke(annotation, NO_ARGUMENT), property.getReturnType()));
                } catch (InvocationTargetException exception) {
                    Throwable cause = exception.getTargetException();
                    if (cause instanceof TypeNotPresentException) {
                        annotationValues.put(property.getName(), new AnnotationValue.ForMissingType<Void, Void>(((TypeNotPresentException) cause).typeName()));
                    } else if (cause instanceof EnumConstantNotPresentException) {
                        annotationValues.put(property.getName(), new AnnotationValue.ForEnumerationDescription.WithUnknownConstant(new TypeDescription.ForLoadedType(((EnumConstantNotPresentException) cause).enumType()), ((EnumConstantNotPresentException) cause).constantName()));
                    } else if (cause instanceof AnnotationTypeMismatchException) {
                        annotationValues.put(property.getName(), new AnnotationValue.ForMismatchedType<Void, Void>(new MethodDescription.ForLoadedMethod(((AnnotationTypeMismatchException) cause).element()), ((AnnotationTypeMismatchException) cause).foundType()));
                    } else if (!(cause instanceof IncompleteAnnotationException)) {
                        throw new IllegalStateException("Cannot read " + property, cause);
                    }
                } catch (IllegalAccessException exception) {
                    throw new IllegalStateException("Cannot access " + property, exception);
                }
            }
            return annotationValues;
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        public static AnnotationValue<?, ?> asValue(Object value, Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings({ "deprecation", "rawtypes" })
        @SuppressFBWarnings(value = "REC_CATCH_EXCEPTION", justification = "Exception should always be wrapped for clarity.")
        public AnnotationValue<?, ?> getValue(MethodDescription.InDefinedShape property) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        public <T extends Annotation> Loadable<T> prepare(Class<T> annotationType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getAnnotationType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A latent description of an annotation value that is defined explicitly.
     */
    class Latent extends AbstractBase {

        /**
         * The type of the annotation.
         */
        private final TypeDescription annotationType;

        /**
         * The values of the annotation mapped by their property name.
         */
        private final Map<String, ? extends AnnotationValue<?, ?>> annotationValues;

        /**
         * Creates a new latent annotation description.
         *
         * @param annotationType   The type of the annotation.
         * @param annotationValues The values of the annotation mapped by their property name.
         */
        protected Latent(TypeDescription annotationType, Map<String, ? extends AnnotationValue<?, ?>> annotationValues) {
            this.annotationType = annotationType;
            this.annotationValues = annotationValues;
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
         * A loadable annotation description of a latent annotation description.
         *
         * @param <S> The annotation type.
         */
        protected class Loadable<S extends Annotation> extends AbstractBase implements AnnotationDescription.Loadable<S> {

            /**
             * The annotation type.
             */
            private final Class<S> annotationType;

            /**
             * Creates a loadable version of a latent annotation description.
             *
             * @param annotationType The annotation type.
             */
            protected Loadable(Class<S> annotationType) {
                this.annotationType = annotationType;
            }

            public S load() {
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
        }
    }

    /**
     * A builder for pragmatically creating {@link net.bytebuddy.description.annotation.AnnotationDescription}.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Builder {

        /**
         * The annotation type.
         */
        private final TypeDescription annotationType;

        /**
         * A mapping of annotation properties to their annotation values.
         */
        private final Map<String, AnnotationValue<?, ?>> annotationValues;

        /**
         * Creates a builder for an annotation description.
         *
         * @param annotationType   The annotation type.
         * @param annotationValues A mapping of annotation properties to their annotation values.
         */
        protected Builder(TypeDescription annotationType, Map<String, AnnotationValue<?, ?>> annotationValues) {
            this.annotationType = annotationType;
            this.annotationValues = annotationValues;
        }

        public static Builder ofType(Class<? extends Annotation> annotationType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Builder ofType(TypeDescription annotationType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, AnnotationValue<?, ?> value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, Enum<?> value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, TypeDescription enumerationType, String value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        public Builder define(String property, EnumerationDescription value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, Annotation annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, AnnotationDescription annotationDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        public Builder define(String property, TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        public <T extends Enum<?>> Builder defineEnumerationArray(String property, Class<T> enumerationType, T... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineEnumerationArray(String property, TypeDescription enumerationType, String... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        public Builder defineEnumerationArray(String property, TypeDescription enumerationType, EnumerationDescription... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        public <T extends Annotation> Builder defineAnnotationArray(String property, Class<T> annotationType, T... annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineAnnotationArray(String property, TypeDescription annotationType, AnnotationDescription... annotationDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineTypeArray(String property, Class<?>... type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineTypeArray(String property, TypeDescription... typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, boolean value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, byte value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, char value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, short value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, int value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, long value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, float value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, double value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder define(String property, String value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, boolean... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, byte... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, char... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, short... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, int... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, long... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, float... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, double... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Builder defineArray(String property, String... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationDescription build() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationDescription build(boolean validated) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
