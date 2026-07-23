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
import net.bytebuddy.build.CachedReturnPlugin;
import net.bytebuddy.description.enumeration.EnumerationDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.type.TypeDefinition;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.utility.nullability.AlwaysNull;
import net.bytebuddy.utility.nullability.MaybeNull;
import java.lang.annotation.Annotation;
import java.lang.annotation.AnnotationTypeMismatchException;
import java.lang.annotation.IncompleteAnnotationException;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Representation of an unloaded annotation value where all values represent either:
 * <ul>
 * <li>Primitive values (as their wrappers), {@link String}s or arrays of primitive types or strings.</li>
 * <li>A {@link TypeDescription} or an array of such a descriptions.</li>
 * <li>An {@link EnumerationDescription} or an array of such a description.</li>
 * <li>An {@link AnnotationDescription} or an array of such a description.</li>
 * </ul>
 * The represented values are not necessarily resolvable, i.e. can contain non-available types, unknown enumeration
 * constants or inconsistent annotations.
 *
 * @param <T> The represented value's unloaded type.
 * @param <S> The represented value's  loaded type.
 */
public interface AnnotationValue<T, S> {

    /**
     * An undefined annotation value.
     */
    @AlwaysNull
    AnnotationValue<?, ?> UNDEFINED = null;

    /**
     * Returns the state of the represented annotation value.
     *
     * @return The state represented by this instance.
     */
    State getState();

    /**
     * Returns the property type of the annotation value.
     *
     * @return The property type of the annotation value.
     */
    Sort getSort();

    /**
     * Filters this annotation value as a valid value of the provided property.
     *
     * @param property The property to filter against.
     * @return This annotation value or a new annotation value that describes why this value is not a valid value for the supplied property.
     */
    AnnotationValue<T, S> filter(MethodDescription.InDefinedShape property);

    /**
     * Filters this annotation value as a valid value of the provided property.
     *
     * @param property       The property to filter against.
     * @param typeDefinition The expected type.
     * @return This annotation value or a new annotation value that describes why this value is not a valid value for the supplied property.
     */
    AnnotationValue<T, S> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition);

    /**
     * Resolves the unloaded value of this annotation. The return value of this method is not defined if this annotation value is invalid.
     *
     * @return The unloaded value of this annotation.
     */
    T resolve();

    /**
     * Resolves the unloaded value of this annotation. The return value of this method is not defined if this annotation value is invalid.
     *
     * @param type The annotation value's unloaded type.
     * @param <W>  The annotation value's unloaded type.
     * @return The unloaded value of this annotation.
     */
    <W> W resolve(Class<? extends W> type);

    /**
     * Returns the loaded value of this annotation.
     *
     * @param classLoader The class loader for loading this value or {@code null} for using the boot loader.
     * @return The loaded value of this annotation.
     */
    Loaded<S> load(@MaybeNull ClassLoader classLoader);

    /**
     * A rendering dispatcher is responsible for resolving annotation values to {@link String} representations.
     */
    enum RenderingDispatcher {

        /**
         * A rendering dispatcher for any VM previous to Java 9.
         */
        LEGACY_VM('[', ']', true) {

            @Override
            public String toSourceString(char value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(long value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(float value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(double value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(String value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(TypeDescription value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A rendering dispatcher for Java 9 onward.
         */
        JAVA_9_CAPABLE_VM('{', '}', true) {

            @Override
            public String toSourceString(char value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(long value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(float value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(double value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(String value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(TypeDescription value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A rendering dispatcher for Java 14 onward.
         */
        JAVA_14_CAPABLE_VM('{', '}', true) {

            @Override
            public String toSourceString(byte value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(char value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(long value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(float value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(double value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(String value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(TypeDescription value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A rendering dispatcher for Java 17 onward.
         */
        JAVA_17_CAPABLE_VM('{', '}', false) {

            @Override
            public String toSourceString(byte value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(char value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(long value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(float value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(double value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(String value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(TypeDescription value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toTypeErrorString(Class<?> type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A rendering dispatcher for Java 19 onward.
         */
        JAVA_19_CAPABLE_VM('{', '}', ClassFileVersion.ofThisVm(ClassFileVersion.JAVA_V5).isLessThan(ClassFileVersion.JAVA_V17)) {

            @Override
            public String toSourceString(byte value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(char value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(long value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(float value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(double value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(String value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toSourceString(TypeDescription value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toTypeErrorString(Class<?> type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        /**
         * The prefix text for describing a mistyped array property.
         */
        private static final String ARRAY_PREFIX = "Array with component tag: ";

        /**
         * The rendering dispatcher for the current VM.
         */
        public static final RenderingDispatcher CURRENT;

        /*
         * Resolves the rendering dispatcher to use.
         */
        static {
            ClassFileVersion classFileVersion = ClassFileVersion.ofThisVm(ClassFileVersion.JAVA_V5);
            if (classFileVersion.isAtLeast(ClassFileVersion.JAVA_V19)) {
                CURRENT = RenderingDispatcher.JAVA_19_CAPABLE_VM;
            } else if (classFileVersion.isAtLeast(ClassFileVersion.JAVA_V17)) {
                CURRENT = RenderingDispatcher.JAVA_17_CAPABLE_VM;
            } else if (classFileVersion.isAtLeast(ClassFileVersion.JAVA_V14)) {
                CURRENT = RenderingDispatcher.JAVA_14_CAPABLE_VM;
            } else if (classFileVersion.isAtLeast(ClassFileVersion.JAVA_V9)) {
                CURRENT = RenderingDispatcher.JAVA_9_CAPABLE_VM;
            } else {
                CURRENT = RenderingDispatcher.LEGACY_VM;
            }
        }

        /**
         * The opening brace of an array {@link String} representation.
         */
        private final char openingBrace;

        /**
         * The closing brace of an array {@link String} representation.
         */
        private final char closingBrace;

        /**
         * If {@code true}, annotation types are represented as integer rather then character value.
         */
        private final boolean componentAsInteger;

        /**
         * Creates a new rendering dispatcher.
         *
         * @param openingBrace       The opening brace of an array {@link String} representation.
         * @param closingBrace       The closing brace of an array {@link String} representation.
         * @param componentAsInteger If {@code true}, annotation types are represented as characters rather then integer values.
         */
        RenderingDispatcher(char openingBrace, char closingBrace, boolean componentAsInteger) {
            this.openingBrace = openingBrace;
            this.closingBrace = closingBrace;
            this.componentAsInteger = componentAsInteger;
        }

        public String toSourceString(boolean value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String toSourceString(byte value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String toSourceString(short value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Represents the supplied {@code char} value as a {@link String}.
         *
         * @param value The {@code char} value to render.
         * @return An appropriate {@link String} representation.
         */
        public abstract String toSourceString(char value);

        public String toSourceString(int value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Represents the supplied {@code long} value as a {@link String}.
         *
         * @param value The {@code long} value to render.
         * @return An appropriate {@link String} representation.
         */
        public abstract String toSourceString(long value);

        /**
         * Represents the supplied {@code float} value as a {@link String}.
         *
         * @param value The {@code float} value to render.
         * @return An appropriate {@link String} representation.
         */
        public abstract String toSourceString(float value);

        /**
         * Represents the supplied {@code double} value as a {@link String}.
         *
         * @param value The {@code double} value to render.
         * @return An appropriate {@link String} representation.
         */
        public abstract String toSourceString(double value);

        /**
         * Represents the supplied {@link String} value as a {@link String}.
         *
         * @param value The {@link String} value to render.
         * @return An appropriate {@link String} representation.
         */
        public abstract String toSourceString(String value);

        /**
         * Represents the supplied {@link TypeDescription} value as a {@link String}.
         *
         * @param value The {@link TypeDescription} value to render.
         * @return An appropriate {@link String} representation.
         */
        public abstract String toSourceString(TypeDescription value);

        public String toSourceString(List<?> values) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String toArrayErrorString(Sort sort) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String toTypeErrorString(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A loaded variant of an {@link AnnotationValue}. While
     * implementations of this value are required to be processed successfully by a
     * {@link java.lang.ClassLoader} they might still be unresolved. Typical errors on loading an annotation
     * value are:
     * <ul>
     * <li>{@link java.lang.annotation.IncompleteAnnotationException}: An annotation does not define a value
     * even though no default value for a property is provided.</li>
     * <li>{@link java.lang.EnumConstantNotPresentException}: An annotation defines an unknown value for
     * a known enumeration.</li>
     * <li>{@link java.lang.annotation.AnnotationTypeMismatchException}: An annotation property is not
     * of the expected type.</li>
     * </ul>
     * Implementations of this interface must implement methods for {@link Object#hashCode()} and
     * {@link Object#toString()} that resemble those used for the annotation values of an actual
     * {@link java.lang.annotation.Annotation} implementation. Also, instances must implement
     * {@link java.lang.Object#equals(Object)} to return {@code true} for other instances of
     * this interface that represent the same annotation value.
     *
     * @param <U> The represented value's type.
     */
    interface Loaded<U> {

        /**
         * Returns the state of the represented loaded annotation value.
         *
         * @return The state represented by this instance.
         */
        State getState();

        /**
         * Resolves the value to the actual value of an annotation. Calling this method might throw a runtime
         * exception if this value is either not defined or not resolved.
         *
         * @return The actual annotation value represented by this instance.
         */
        U resolve();

        /**
         * Resolves the value to the actual value of an annotation. Calling this method might throw a runtime
         * exception if this value is either not defined or not resolved.
         *
         * @param type The value's loaded type.
         * @param <V>  The value's loaded type.
         * @return The actual annotation value represented by this instance.
         */
        <V> V resolve(Class<? extends V> type);

        /**
         * Verifies if this loaded value represents the supplied loaded value.
         *
         * @param value A loaded annotation value.
         * @return {@code true} if the supplied annotation value is represented by this annotation value.
         */
        boolean represents(Object value);

        /**
         * An abstract base implementation of a loaded annotation value.
         *
         * @param <W> The represented loaded type.
         */
        abstract class AbstractBase<W> implements Loaded<W> {

            public <X> X resolve(Class<? extends X> type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A base implementation for an unresolved property.
             *
             * @param <Z> The represented loaded type.
             */
            public abstract static class ForUnresolvedProperty<Z> extends AbstractBase<Z> {

                public State getState() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean represents(Object value) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * Represents the state of an {@link AnnotationValue}.
     */
    enum State {

        /**
         * An undefined annotation value describes an annotation property which is missing such that
         * an {@link java.lang.annotation.IncompleteAnnotationException} would be thrown.
         */
        UNDEFINED,
        /**
         * An unresolved annotation value describes an annotation property which does not represent a
         * valid value but an exceptional state.
         */
        UNRESOLVED,
        /**
         * A resolved annotation value describes an annotation property with an actual value.
         */
        RESOLVED;

        public boolean isDefined() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isResolved() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * Represents the sort of an {@link AnnotationValue}.
     */
    enum Sort {

        /**
         * A {@code boolean}-typed property.
         */
        BOOLEAN('Z'),
        /**
         * A {@code byte}-typed property.
         */
        BYTE('B'),
        /**
         * A {@code short}-typed property.
         */
        SHORT('S'),
        /**
         * A {@code char}-typed property.
         */
        CHARACTER('C'),
        /**
         * An {@code int}-typed property.
         */
        INTEGER('I'),
        /**
         * A {@code long}-typed property.
         */
        LONG('J'),
        /**
         * A {@code float}-typed property.
         */
        FLOAT('F'),
        /**
         * A {@code double}-typed property.
         */
        DOUBLE('D'),
        /**
         * A {@link String}-typed property.
         */
        STRING('s'),
        /**
         * A {@link Class}-typed property.
         */
        TYPE('c'),
        /**
         * A {@link Enum}-typed property.
         */
        ENUMERATION('e'),
        /**
         * A {@link Annotation}-typed property.
         */
        ANNOTATION('@'),
        /**
         * An array-typed property.
         */
        ARRAY('['),
        /**
         * A property without a well-defined value.
         */
        NONE(0);

        /**
         * The property's tag.
         */
        private final int tag;

        /**
         * Creates a new sort.
         *
         * @param tag The property's tag.
         */
        Sort(int tag) {
            this.tag = tag;
        }

        public static Sort of(TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected int getTag() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isDefined() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * An abstract base implementation of an unloaded annotation value.
     *
     * @param <U> The represented unloaded type.
     * @param <V> The represented loaded type.
     */
    abstract class AbstractBase<U, V> implements AnnotationValue<U, V> {

        public <W> W resolve(Class<? extends W> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<U, V> filter(MethodDescription.InDefinedShape property) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * Represents a primitive value, a {@link java.lang.String} or an array of the latter types.
     *
     * @param <U> The type where primitive values are represented by their boxed type.
     */
    class ForConstant<U> extends AbstractBase<U, U> {

        /**
         * The represented value.
         */
        private final U value;

        /**
         * The property delegate for the value's type.
         */
        private final PropertyDelegate propertyDelegate;

        /**
         * Creates a new constant annotation value.
         *
         * @param value            The represented value.
         * @param propertyDelegate The property delegate for the value's type.
         */
        protected ForConstant(U value, PropertyDelegate propertyDelegate) {
            this.value = value;
            this.propertyDelegate = propertyDelegate;
        }

        public static AnnotationValue<Boolean, Boolean> of(boolean value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<Byte, Byte> of(byte value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<Short, Short> of(short value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<Character, Character> of(char value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<Integer, Integer> of(int value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<Long, Long> of(long value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<Float, Float> of(float value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<Double, Double> of(double value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<String, String> of(String value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<boolean[], boolean[]> of(boolean... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<byte[], byte[]> of(byte... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<short[], short[]> of(short... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<char[], char[]> of(char... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<int[], int[]> of(int... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<long[], long[]> of(long... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<float[], float[]> of(float... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<double[], double[]> of(double... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<String[], String[]> of(String... value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static AnnotationValue<?, ?> of(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<U, U> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public U resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue.Loaded<U> load(@MaybeNull ClassLoader classLoader) {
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
         * A property delegate for a constant annotation value.
         */
        protected interface PropertyDelegate {

            /**
             * Copies the provided value, if it is not immutable.
             *
             * @param value The value to copy.
             * @param <S>   The value's type.
             * @return A copy of the provided instance or the provided value, if it is immutable.
             */
            <S> S copy(S value);

            /**
             * Computes the value's hash code.
             *
             * @param value The value for which to compute the hash code.
             * @return The hash code of the provided value.
             */
            int hashCode(Object value);

            /**
             * Determines if another value is equal to a constant annotation value.
             *
             * @param self  The value that is represented as a constant annotation value.
             * @param other Any other value for which to determine equality.
             * @return {@code true} if the provided value is equal to the represented value.
             */
            boolean equals(Object self, Object other);

            /**
             * Renders the supplied value as a {@link String}.
             *
             * @param value The value to render.
             * @return An appropriate {@link String} representation of the provided value.
             */
            String toString(Object value);

            /**
             * A property delegate for a non-array type.
             */
            enum ForNonArrayType implements PropertyDelegate {

                /**
                 * A property delegate for a {@code boolean} value.
                 */
                BOOLEAN {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code byte} value.
                 */
                BYTE {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code short} value.
                 */
                SHORT {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code char} value.
                 */
                CHARACTER {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code int} value.
                 */
                INTEGER {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code long} value.
                 */
                LONG {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code float} value.
                 */
                FLOAT {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code double} value.
                 */
                DOUBLE {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@link String} value.
                 */
                STRING {

                    public String toString(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ;

                public <S> S copy(S value) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int hashCode(Object value) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean equals(Object self, Object other) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A property delegate for an array type of a constant value.
             */
            enum ForArrayType implements PropertyDelegate {

                /**
                 * A property delegate for a {@code boolean[]} value.
                 */
                BOOLEAN {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code byte[]} value.
                 */
                BYTE {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code short[]} value.
                 */
                SHORT {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code char[]} value.
                 */
                CHARACTER {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code int[]} value.
                 */
                INTEGER {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code long[]} value.
                 */
                LONG {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code float[]} value.
                 */
                FLOAT {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code double[]} value.
                 */
                DOUBLE {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A property delegate for a {@code String[]} value.
                 */
                STRING {

                    @Override
                    protected Object doCopy(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int hashCode(Object value) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public boolean equals(Object self, Object other) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected String toString(Object array, int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ;

                @SuppressWarnings("unchecked")
                public <S> S copy(S value) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Creates a copy of the provided array.
                 *
                 * @param value The array to copy.
                 * @return A shallow copy of the provided array.
                 */
                protected abstract Object doCopy(Object value);

                public String toString(Object value) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Renders the array element at the specified index.
                 *
                 * @param array The array for which an element should be rendered.
                 * @param index The index of the array element to render.
                 * @return A {@link String} representation of the array element at the supplied index.
                 */
                protected abstract String toString(Object array, int index);
            }
        }

        /**
         * Represents a trivial loaded value.
         *
         * @param <V> The annotation properties type.
         */
        protected static class Loaded<V> extends AnnotationValue.Loaded.AbstractBase<V> {

            /**
             * The represented value.
             */
            private final V value;

            /**
             * The property delegate for the value's type.
             */
            private final PropertyDelegate propertyDelegate;

            /**
             * Creates a new loaded representation of a constant value.
             *
             * @param value            The represented value.
             * @param propertyDelegate The property delegate for the value's type.
             */
            protected Loaded(V value, PropertyDelegate propertyDelegate) {
                this.value = value;
                this.propertyDelegate = propertyDelegate;
            }

            public State getState() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public V resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(Object value) {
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
    }

    /**
     * A description of an {@link java.lang.annotation.Annotation} as a value of another annotation.
     *
     * @param <U> The type of the annotation.
     */
    class ForAnnotationDescription<U extends Annotation> extends AbstractBase<AnnotationDescription, U> {

        /**
         * The annotation description that this value represents.
         */
        private final AnnotationDescription annotationDescription;

        /**
         * Creates a new annotation value for a given annotation description.
         *
         * @param annotationDescription The annotation description that this value represents.
         */
        public ForAnnotationDescription(AnnotationDescription annotationDescription) {
            this.annotationDescription = annotationDescription;
        }

        public static <V extends Annotation> AnnotationValue<AnnotationDescription, V> of(TypeDescription annotationType, Map<String, ? extends AnnotationValue<?, ?>> annotationValues) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<AnnotationDescription, U> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationDescription resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        public AnnotationValue.Loaded<U> load(@MaybeNull ClassLoader classLoader) {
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

        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A loaded version of the described annotation.
         *
         * @param <V> The annotation type.
         */
        public static class Loaded<V extends Annotation> extends AnnotationValue.Loaded.AbstractBase<V> {

            /**
             * The loaded version of the represented annotation.
             */
            private final V annotation;

            /**
             * Creates a representation of a loaded annotation.
             *
             * @param annotation The represented annotation.
             */
            public Loaded(V annotation) {
                this.annotation = annotation;
            }

            public State getState() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public V resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(Object value) {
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

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A description of an {@link java.lang.Enum} as a value of an annotation.
     *
     * @param <U> The type of the enumeration.
     */
    class ForEnumerationDescription<U extends Enum<U>> extends AbstractBase<EnumerationDescription, U> {

        /**
         * The enumeration that is represented.
         */
        private final EnumerationDescription enumerationDescription;

        /**
         * Creates a new description of an annotation value for a given enumeration.
         *
         * @param enumerationDescription The enumeration that is to be represented.
         */
        public ForEnumerationDescription(EnumerationDescription enumerationDescription) {
            this.enumerationDescription = enumerationDescription;
        }

        public static <V extends Enum<V>> AnnotationValue<EnumerationDescription, V> of(EnumerationDescription value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public EnumerationDescription resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<EnumerationDescription, U> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        public AnnotationValue.Loaded<U> load(@MaybeNull ClassLoader classLoader) {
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

        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A loaded representation of an enumeration value.
         *
         * @param <V> The type of the represented enumeration.
         */
        public static class Loaded<V extends Enum<V>> extends AnnotationValue.Loaded.AbstractBase<V> {

            /**
             * The represented enumeration.
             */
            private final V enumeration;

            /**
             * Creates a loaded version of an enumeration description.
             *
             * @param enumeration The represented enumeration.
             */
            public Loaded(V enumeration) {
                this.enumeration = enumeration;
            }

            public State getState() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public V resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(Object value) {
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

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * <p>
             * Represents an annotation's enumeration value for a runtime type that is not an enumeration type.
             * </p>
             * <p>
             * <b>Note</b>: Neither of {@link Object#hashCode()}, {@link Object#toString()} and
             * {@link java.lang.Object#equals(Object)} are implemented specifically what resembles the way
             * such exceptional states are represented in the Open JDK's annotation implementations.
             * </p>
             */
            public static class WithIncompatibleRuntimeType extends AnnotationValue.Loaded.AbstractBase<Enum<?>> {

                /**
                 * The runtime type which is not an enumeration type.
                 */
                private final Class<?> type;

                /**
                 * Creates a new representation for an incompatible runtime type.
                 *
                 * @param type The runtime type which is not an enumeration type.
                 */
                public WithIncompatibleRuntimeType(Class<?> type) {
                    this.type = type;
                }

                public State getState() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Enum<?> resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean represents(Object value) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
                /* hashCode, equals and toString are intentionally not implemented */
            }
        }

        /**
         * Represents a property with an enumeration constant that is not defined by an enumeration type.
         *
         * @param <U> The enumerationl type.
         */
        public static class WithUnknownConstant<U extends Enum<U>> extends AbstractBase<EnumerationDescription, U> {

            /**
             * A description of the enumeration type.
             */
            private final TypeDescription typeDescription;

            /**
             * The enumeration constant value.
             */
            private final String value;

            /**
             * Creates a property description for an enumeration value that does not exist for the enumeration type.
             *
             * @param typeDescription A description of the enumeration type.
             * @param value           The enumeration constant value.
             */
            public WithUnknownConstant(TypeDescription typeDescription, String value) {
                this.typeDescription = typeDescription;
                this.value = value;
            }

            public State getState() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Sort getSort() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AnnotationValue<EnumerationDescription, U> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public EnumerationDescription resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @SuppressWarnings("unchecked")
            public AnnotationValue.Loaded<U> load(@MaybeNull ClassLoader classLoader) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /* does not implement hashCode and equals method to mimic OpenJDK behavior. */
            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Represents a property with an enumeration constant that is not defined by an enumeration type.
             */
            public static class Loaded extends AnnotationValue.Loaded.AbstractBase.ForUnresolvedProperty<Enum<?>> {

                /**
                 * The loaded enumeration type.
                 */
                private final Class<? extends Enum<?>> enumType;

                /**
                 * The value for which no enumeration constant exists at runtime.
                 */
                private final String value;

                /**
                 * Creates a new representation for an unknown enumeration constant of an annotation.
                 *
                 * @param enumType The loaded enumeration type.
                 * @param value    The value for which no enumeration constant exists at runtime.
                 */
                public Loaded(Class<? extends Enum<?>> enumType, String value) {
                    this.enumType = enumType;
                    this.value = value;
                }

                public Enum<?> resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /* does not implement hashCode and equals method to mimic OpenJDK behavior. */
                @Override
                public String toString() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * A description of a {@link java.lang.Class} as a value of an annotation.
     *
     * @param <U> The type of the {@link java.lang.Class} that is described.
     */
    class ForTypeDescription<U extends Class<U>> extends AbstractBase<TypeDescription, U> {

        /**
         * Indicates to a class loading process that class initializers are not required to be executed when loading a type.
         */
        private static final boolean NO_INITIALIZATION = false;

        /**
         * A map of primitive types to their loaded representation.
         */
        private static final Map<TypeDescription, Class<?>> PRIMITIVE_TYPES;

        /*
         * Initializes the maps of primitive types by their description.
         */
        static {
            PRIMITIVE_TYPES = new HashMap<TypeDescription, Class<?>>();
            for (Class<?> type : new Class<?>[] { boolean.class, byte.class, short.class, char.class, int.class, long.class, float.class, double.class, void.class }) {
                PRIMITIVE_TYPES.put(TypeDescription.ForLoadedType.of(type), type);
            }
        }

        /**
         * A description of the represented type.
         */
        private final TypeDescription typeDescription;

        /**
         * Creates a new annotation value that represents a type.
         *
         * @param typeDescription The represented type.
         */
        public ForTypeDescription(TypeDescription typeDescription) {
            this.typeDescription = typeDescription;
        }

        public static <V extends Class<V>> AnnotationValue<TypeDescription, V> of(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<TypeDescription, U> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        public AnnotationValue.Loaded<U> load(@MaybeNull ClassLoader classLoader) {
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

        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A loaded annotation value for a given type.
         *
         * @param <U> The represented type.
         */
        protected static class Loaded<U extends Class<U>> extends AnnotationValue.Loaded.AbstractBase<U> {

            /**
             * The represented type.
             */
            private final U type;

            /**
             * Creates a new loaded annotation value for a given type.
             *
             * @param type The represented type.
             */
            public Loaded(U type) {
                this.type = type;
            }

            public State getState() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public U resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(Object value) {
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

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * Describes a complex array that is the value of an annotation. Complex arrays are arrays that might trigger the loading
     * of user-defined types, i.e. {@link java.lang.Class}, {@link java.lang.annotation.Annotation} and {@link java.lang.Enum}
     * instances.
     *
     * @param <U> The array type of the annotation's value when it is not loaded.
     * @param <V> The array type of the annotation's value when it is loaded.
     */
    class ForDescriptionArray<U, V> extends AbstractBase<U, V> {

        /**
         * The component type for arrays containing unloaded versions of the annotation array's values.
         */
        private final Class<?> unloadedComponentType;

        /**
         * A description of the component type when it is loaded.
         */
        private final TypeDescription componentType;

        /**
         * A list of values of the array elements.
         */
        private final List<? extends AnnotationValue<?, ?>> values;

        /**
         * Creates a new complex array.
         *
         * @param unloadedComponentType The component type for arrays containing unloaded versions of the annotation array's values.
         * @param componentType         A description of the component type when it is loaded.
         * @param values                A list of values of the array elements.
         */
        public ForDescriptionArray(Class<?> unloadedComponentType, TypeDescription componentType, List<? extends AnnotationValue<?, ?>> values) {
            this.unloadedComponentType = unloadedComponentType;
            this.componentType = componentType;
            this.values = values;
        }

        public static <W extends Enum<W>> AnnotationValue<EnumerationDescription[], W[]> of(TypeDescription enumerationType, EnumerationDescription[] enumerationDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static <W extends Annotation> AnnotationValue<AnnotationDescription[], W[]> of(TypeDescription annotationType, AnnotationDescription[] annotationDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings({ "unchecked", "rawtypes", "cast" })
        public static AnnotationValue<TypeDescription[], Class<?>[]> of(TypeDescription[] typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public AnnotationValue<U, V> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public U resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        public AnnotationValue.Loaded<V> load(@MaybeNull ClassLoader classLoader) {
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
         * Represents a loaded complex array.
         *
         * @param <W> The type of the loaded array.
         */
        protected static class Loaded<W> extends AnnotationValue.Loaded.AbstractBase<W> {

            /**
             * The loaded component type of the array.
             */
            private final Class<W> componentType;

            /**
             * A list of loaded values that the represented array contains.
             */
            private final List<AnnotationValue.Loaded<?>> values;

            /**
             * Creates a new loaded value representing a complex array.
             *
             * @param componentType The loaded component type of the array.
             * @param values        A list of loaded values that the represented array contains.
             */
            protected Loaded(Class<W> componentType, List<AnnotationValue.Loaded<?>> values) {
                this.componentType = componentType;
                this.values = values;
            }

            public State getState() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public W resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(Object value) {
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
    }

    /**
     * An annotation value for a type that could not be loaded.
     *
     * @param <U> The type of the annotation's value when it is not loaded.
     * @param <V> The type of the annotation's value when it is loaded.
     */
    class ForMissingType<U, V> extends AbstractBase<U, V> {

        /**
         * The type's binary name.
         */
        private final String typeName;

        /**
         * Creates a new annotation value for a type that cannot be loaded.
         *
         * @param typeName The type's binary name.
         */
        public ForMissingType(String typeName) {
            this.typeName = typeName;
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<U, V> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public U resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue.Loaded<V> load(@MaybeNull ClassLoader classLoader) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /* does not implement hashCode and equals method to mimic OpenJDK behavior. */
        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Represents a missing type during an annotation's resolution.
         *
         * @param <U> The represented type.
         */
        public static class Loaded<U> extends AnnotationValue.Loaded.AbstractBase.ForUnresolvedProperty<U> {

            /**
             * The type's binary name.
             */
            private final String typeName;

            /**
             * The exception describing the missing type.
             */
            private final ClassNotFoundException exception;

            /**
             * The type's binary name.
             *
             * @param typeName  The type's binary name.
             * @param exception The exception describing the missing type.
             */
            public Loaded(String typeName, ClassNotFoundException exception) {
                this.typeName = typeName;
                this.exception = exception;
            }

            public U resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * Describes an annotation value that does not match the annotation' type for a property.
     *
     * @param <U> The type of the annotation's value when it is not loaded.
     * @param <V> The type of the annotation's value when it is loaded.
     */
    class ForMismatchedType<U, V> extends AbstractBase<U, V> {

        /**
         * The property that does not defines a non-matching value.
         */
        private final MethodDescription.InDefinedShape property;

        /**
         * A value description of the property.
         */
        private final String value;

        /**
         * Creates an annotation description for a mismatched type.
         *
         * @param property The property that does not defines a non-matching value.
         * @param value    A value description of the property.
         */
        public ForMismatchedType(MethodDescription.InDefinedShape property, String value) {
            this.property = property;
            this.value = value;
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<U, V> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public U resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue.Loaded<V> load(@MaybeNull ClassLoader classLoader) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /* does not implement hashCode and equals method to mimic OpenJDK behavior. */
        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Describes an annotation value for a property that is not assignable to it.
         *
         * @param <W> The type of the annotation's expected value.
         */
        public static class Loaded<W> extends AnnotationValue.Loaded.AbstractBase.ForUnresolvedProperty<W> {

            /**
             * The annotation property that is not well-defined.
             */
            private final Method property;

            /**
             * A value description of the incompatible property or {@code null}.
             */
            private final String value;

            /**
             * Creates a new loaded version of a property with an incompatible type.
             *
             * @param property The annotation property that is not well-defined.
             * @param value    A value description of the incompatible property or {@code null}.
             */
            public Loaded(Method property, String value) {
                this.property = property;
                this.value = value;
            }

            public W resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * Represents a missing annotation property which is not represented by a default value.
     *
     * @param <U> The type of the annotation's value when it is not loaded.
     * @param <V> The type of the annotation's value when it is loaded.
     */
    class ForMissingValue<U, V> extends AnnotationValue.AbstractBase<U, V> {

        /**
         * The annotation type for which a property is not defined.
         */
        private final TypeDescription typeDescription;

        /**
         * The name of the property without an annotation value.
         */
        private final String property;

        /**
         * Creates a new missing annotation value.
         *
         * @param typeDescription The annotation type for which a property is not defined.
         * @param property        The name of the property without an annotation value.
         */
        public ForMissingValue(TypeDescription typeDescription, String property) {
            this.typeDescription = typeDescription;
            this.property = property;
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<U, V> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressWarnings("unchecked")
        public AnnotationValue.Loaded<V> load(@MaybeNull ClassLoader classLoader) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public U resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /* does not implement hashCode and equals method to mimic OpenJDK behavior. Does never appear in toString methods. */
        /**
         * Describes an annotation value for a property that is not assignable to it.
         *
         * @param <W> The type of the annotation's expected value.
         */
        public static class Loaded<W> extends AnnotationValue.Loaded.AbstractBase<W> {

            /**
             * The annotation type.
             */
            private final Class<? extends Annotation> type;

            /**
             * The name of the property for which the annotation value is missing.
             */
            private final String property;

            /**
             * Creates a new loaded representation for an unresolved property.
             *
             * @param type     The annotation type.
             * @param property The name of the property for which the annotation value is missing.
             */
            public Loaded(Class<? extends Annotation> type, String property) {
                this.type = type;
                this.property = property;
            }

            public State getState() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public W resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(Object value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
            /* does not implement hashCode and equals method to mimic OpenJDK behavior. Does never appear in toString methods. */
        }
    }

    /**
     * Represents an annotation value where its declared type does not fulfil an expectation.
     *
     * @param <U> The type of the annotation's value when it is not loaded.
     * @param <V> The type of the annotation's value when it is loaded.
     */
    class ForIncompatibleType<U, V> extends AnnotationValue.AbstractBase<U, V> {

        /**
         * A description of the type that does not fulfil an expectation.
         */
        private final TypeDescription typeDescription;

        /**
         * Creates a new description for an annotation value that does not fulfil expectations.
         *
         * @param typeDescription A description of the type that does not fulfil the expectations.
         */
        public ForIncompatibleType(TypeDescription typeDescription) {
            this.typeDescription = typeDescription;
        }

        public State getState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue<U, V> filter(MethodDescription.InDefinedShape property, TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public U resolve() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationValue.Loaded<V> load(@MaybeNull ClassLoader classLoader) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /* does not implement hashCode and equals method to mimic OpenJDK behavior. */
        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A description of annotation value for a type that does not fulfil an expectation.
         *
         * @param <W> The type of the annotation's expected value.
         */
        public static class Loaded<W> extends AnnotationValue.Loaded.AbstractBase.ForUnresolvedProperty<W> {

            /**
             * The type that does not fulfil an expectation.
             */
            private final Class<?> type;

            /**
             * Creates a new description of an annotation.
             *
             * @param type The type that does not fulfil an expectation.
             */
            public Loaded(Class<?> type) {
                this.type = type;
            }

            public W resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /* does not implement hashCode and equals method to mimic OpenJDK behavior. */
            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }
}
