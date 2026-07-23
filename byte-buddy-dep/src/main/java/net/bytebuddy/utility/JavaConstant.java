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
package net.bytebuddy.utility;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.AccessControllerPlugin;
import net.bytebuddy.description.enumeration.EnumerationDescription;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.constant.ClassConstant;
import net.bytebuddy.implementation.bytecode.constant.DoubleConstant;
import net.bytebuddy.implementation.bytecode.constant.FloatConstant;
import net.bytebuddy.implementation.bytecode.constant.IntegerConstant;
import net.bytebuddy.implementation.bytecode.constant.JavaConstantValue;
import net.bytebuddy.implementation.bytecode.constant.LongConstant;
import net.bytebuddy.implementation.bytecode.constant.TextConstant;
import net.bytebuddy.pool.TypePool;
import net.bytebuddy.utility.dispatcher.JavaDispatcher;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.security.PrivilegedAction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Represents a constant-pool constant within a Java class file.
 */
public interface JavaConstant extends ConstantValue {

    /**
     * Returns this constant as a Java {@code java.lang.constant.ConstantDesc} if the current VM is of at least version 12.
     * If the current VM is of an older version and does not support the type, an exception is thrown.
     *
     * @return This constant as a Java {@code java.lang.constant.ConstantDesc}.
     */
    Object toDescription();

    /**
     * Applies the supplied visitor to this constant type with its respective callback.
     *
     * @param visitor The visitor to dispatch.
     * @param <T>     The type of the value that is returned by the visitor.
     * @return The value that is returned by the supplied visitor.
     */
    <T> T accept(Visitor<T> visitor);

    /**
     * A visitor to resolve a {@link JavaConstant} based on its implementation.
     *
     * @param <T> The type of the value that is returned by this visitor.
     */
    interface Visitor<T> {

        /**
         * Invoked on a {@link Simple} constant that represents itself. Such values are of type
         * {@link Integer}, {@link Long}, {@link Float}, {@link Double} or {@link String}.
         *
         * @param constant The simple constant.
         * @return The returned value.
         */
        T onValue(Simple<?> constant);

        /**
         * Invoked on a {@link Simple} constant that represents a {@link TypeDescription}.
         *
         * @param constant The simple constant.
         * @return The returned value.
         */
        T onType(Simple<TypeDescription> constant);

        /**
         * Invoked on a constant that represents a {@link MethodType}.
         *
         * @param constant The method type constant.
         * @return The returned value.
         */
        T onMethodType(MethodType constant);

        /**
         * Invoked on a constant that represents a {@link MethodHandle}.
         *
         * @param constant The method handle constant.
         * @return The returned value.
         */
        T onMethodHandle(MethodHandle constant);

        /**
         * Invoked on a {@link Dynamic} constant.
         *
         * @param constant The dynamic constant.
         * @return The returned value.
         */
        T onDynamic(Dynamic constant);

        /**
         * A non-operational implementation of a {@link Visitor} for a {@link JavaConstant}.
         */
        enum NoOp implements Visitor<JavaConstant> {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public JavaConstant onValue(Simple<?> constant) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public JavaConstant onType(Simple<TypeDescription> constant) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public JavaConstant onMethodType(MethodType constant) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public JavaConstant onMethodHandle(MethodHandle constant) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public JavaConstant onDynamic(Dynamic constant) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * Represents a simple Java constant, either a primitive constant, a {@link String} or a {@link Class}.
     *
     * @param <T> The represented type.
     */
    abstract class Simple<T> implements JavaConstant {

        /**
         * A dispatcher for interaction with {@code java.lang.constant.ClassDesc}.
         */
        protected static final Dispatcher CONSTANT_DESC = doPrivileged(JavaDispatcher.of(Dispatcher.class));

        /**
         * A dispatcher for interaction with {@code java.lang.constant.ClassDesc}.
         */
        protected static final Dispatcher.OfClassDesc CLASS_DESC = doPrivileged(JavaDispatcher.of(Dispatcher.OfClassDesc.class));

        /**
         * A dispatcher for interaction with {@code java.lang.constant.MethodTypeDesc}.
         */
        protected static final Dispatcher.OfMethodTypeDesc METHOD_TYPE_DESC = doPrivileged(JavaDispatcher.of(Dispatcher.OfMethodTypeDesc.class));

        /**
         * A dispatcher for interaction with {@code java.lang.constant.MethodHandleDesc}.
         */
        protected static final Dispatcher.OfMethodHandleDesc METHOD_HANDLE_DESC = doPrivileged(JavaDispatcher.of(Dispatcher.OfMethodHandleDesc.class));

        /**
         * A dispatcher for interaction with {@code java.lang.constant.DirectMethodHandleDesc}.
         */
        protected static final Dispatcher.OfDirectMethodHandleDesc DIRECT_METHOD_HANDLE_DESC = doPrivileged(JavaDispatcher.of(Dispatcher.OfDirectMethodHandleDesc.class));

        /**
         * A dispatcher for interaction with {@code java.lang.constant.DirectMethodHandleDesc}.
         */
        protected static final Dispatcher.OfDirectMethodHandleDesc.ForKind DIRECT_METHOD_HANDLE_DESC_KIND = doPrivileged(JavaDispatcher.of(Dispatcher.OfDirectMethodHandleDesc.ForKind.class));

        /**
         * A dispatcher for interaction with {@code java.lang.constant.DirectMethodHandleDesc}.
         */
        protected static final Dispatcher.OfDynamicConstantDesc DYNAMIC_CONSTANT_DESC = doPrivileged(JavaDispatcher.of(Dispatcher.OfDynamicConstantDesc.class));

        /**
         * The represented constant pool value.
         */
        protected final T value;

        /**
         * A description of the type of the constant.
         */
        private final TypeDescription typeDescription;

        /**
         * Creates a simple Java constant.
         *
         * @param value           The represented constant pool value.
         * @param typeDescription A description of the type of the constant.
         */
        protected Simple(T value, TypeDescription typeDescription) {
            this.value = value;
            this.typeDescription = typeDescription;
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

        public static JavaConstant ofAsm(TypePool typePool, Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofLoaded(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        protected static JavaConstant ofLoadedOrNull(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofDescription(Object value, @MaybeNull ClassLoader classLoader) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofDescription(Object value, ClassFileLocator classFileLocator) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofDescription(Object value, TypePool typePool) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant of(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant wrap(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static List<JavaConstant> wrap(List<?> values) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public T getValue() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getTypeDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public int hashCode() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean equals(@MaybeNull Object object) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Represents a trivial constant value that represents itself.
         *
         * @param <S> The represented type.
         */
        protected abstract static class OfTrivialValue<S> extends JavaConstant.Simple<S> {

            /**
             * Creates a representation of a trivial constant that represents itself.
             *
             * @param value           The represented value.
             * @param typeDescription The represented value's type.
             */
            protected OfTrivialValue(S value, TypeDescription typeDescription) {
                super(value, typeDescription);
            }

            public Object toDescription() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public <T> T accept(Visitor<T> visitor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected static class ForInteger extends OfTrivialValue<Integer> {

                public ForInteger(Integer value) {
                    super(value, TypeDescription.ForLoadedType.of(int.class));
                }

                public StackManipulation toStackManipulation() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            protected static class ForLong extends OfTrivialValue<Long> {

                public ForLong(Long value) {
                    super(value, TypeDescription.ForLoadedType.of(long.class));
                }

                public StackManipulation toStackManipulation() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            protected static class ForFloat extends OfTrivialValue<Float> {

                public ForFloat(Float value) {
                    super(value, TypeDescription.ForLoadedType.of(float.class));
                }

                public StackManipulation toStackManipulation() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            protected static class ForDouble extends OfTrivialValue<Double> {

                public ForDouble(Double value) {
                    super(value, TypeDescription.ForLoadedType.of(double.class));
                }

                public StackManipulation toStackManipulation() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            protected static class ForString extends OfTrivialValue<String> {

                public ForString(String value) {
                    super(value, TypeDescription.ForLoadedType.of(String.class));
                }

                public StackManipulation toStackManipulation() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * Represents a type constant.
         */
        protected static class OfTypeDescription extends JavaConstant.Simple<TypeDescription> {

            /**
             * Creates a type constant.
             *
             * @param value The represented type.
             */
            protected OfTypeDescription(TypeDescription value) {
                super(value, TypeDescription.ForLoadedType.of(Class.class));
            }

            public Object toDescription() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackManipulation toStackManipulation() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public <T> T accept(Visitor<T> visitor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A dispatcher to represent {@code java.lang.constant.ConstantDesc}.
         */
        @JavaDispatcher.Proxied("java.lang.constant.ConstantDesc")
        protected interface Dispatcher {

            /**
             * Checks if the supplied instance is of the type of this dispatcher.
             *
             * @param instance The instance to verify.
             * @return {@code true} if the instance is of the supplied type.
             */
            @JavaDispatcher.Instance
            boolean isInstance(Object instance);

            /**
             * Returns an array of the dispatcher type.
             *
             * @param length The length of the array.
             * @return An array of the type that is represented by this dispatcher with the given length.
             */
            @JavaDispatcher.Container
            Object[] toArray(int length);

            /**
             * A dispatcher to represent {@code java.lang.constant.ClassDesc}.
             */
            @JavaDispatcher.Proxied("java.lang.constant.ClassDesc")
            interface OfClassDesc extends Dispatcher {

                /**
                 * Resolves a {@code java.lang.constant.ClassDesc} of a descriptor.
                 *
                 * @param descriptor The descriptor to resolve.
                 * @return An appropriate {@code java.lang.constant.ClassDesc}.
                 */
                @JavaDispatcher.IsStatic
                Object ofDescriptor(String descriptor);

                /**
                 * Returns the descriptor of the supplied class description.
                 *
                 * @param value The {@code java.lang.constant.ClassDesc} to resolve.
                 * @return The class's descriptor.
                 */
                String descriptorString(Object value);
            }

            /**
             * A dispatcher to represent {@code java.lang.constant.MethodTypeDesc}.
             */
            @JavaDispatcher.Proxied("java.lang.constant.MethodTypeDesc")
            interface OfMethodTypeDesc extends Dispatcher {

                /**
                 * Resolves a {@code java.lang.constant.MethodTypeDesc} from descriptions of the return type descriptor and parameter types.
                 *
                 * @param returnType    A {@code java.lang.constant.ClassDesc} representing the return type.
                 * @param parameterType An array of {@code java.lang.constant.ClassDesc}s representing the parameter types.
                 * @return An appropriate {@code java.lang.constant.MethodTypeDesc}.
                 */
                @JavaDispatcher.IsStatic
                Object of(@JavaDispatcher.Proxied("java.lang.constant.ClassDesc") Object returnType, @JavaDispatcher.Proxied("java.lang.constant.ClassDesc") Object[] parameterType);

                /**
                 * Returns a {@code java.lang.constant.MethodTypeDesc} for a given descriptor.
                 *
                 * @param descriptor The method type's descriptor.
                 * @return A {@code java.lang.constant.MethodTypeDesc} of the supplied descriptor
                 */
                @JavaDispatcher.IsStatic
                Object ofDescriptor(String descriptor);

                /**
                 * Returns the return type of a {@code java.lang.constant.MethodTypeDesc}.
                 *
                 * @param value The {@code java.lang.constant.MethodTypeDesc} to resolve.
                 * @return A {@code java.lang.constant.ClassDesc} of the supplied {@code java.lang.constant.MethodTypeDesc}'s return type.
                 */
                Object returnType(Object value);

                /**
                 * Returns the parameter types of a {@code java.lang.constant.MethodTypeDesc}.
                 *
                 * @param value The {@code java.lang.constant.MethodTypeDesc} to resolve.
                 * @return An array of {@code java.lang.constant.ClassDesc} of the supplied {@code java.lang.constant.MethodTypeDesc}'s parameter types.
                 */
                Object[] parameterArray(Object value);
            }

            /**
             * A dispatcher to represent {@code java.lang.constant.MethodHandleDesc}.
             */
            @JavaDispatcher.Proxied("java.lang.constant.MethodHandleDesc")
            interface OfMethodHandleDesc extends Dispatcher {

                /**
                 * Resolves a {@code java.lang.constant.MethodHandleDesc}.
                 *
                 * @param kind       The {@code java.lang.constant.DirectMethodHandleDesc$Kind} of the resolved method handle description.
                 * @param owner      The {@code java.lang.constant.ClassDesc} of the resolved method handle description's owner type.
                 * @param name       The name of the method handle to resolve.
                 * @param descriptor A descriptor of the lookup type.
                 * @return An {@code java.lang.constant.MethodTypeDesc} representing the invocation type.
                 */
                @JavaDispatcher.IsStatic
                Object of(@JavaDispatcher.Proxied("java.lang.constant.DirectMethodHandleDesc$Kind") Object kind, @JavaDispatcher.Proxied("java.lang.constant.ClassDesc") Object owner, String name, String descriptor);

                /**
                 * Resolves a {@code java.lang.constant.MethodTypeDesc} representing the invocation type of
                 * the supplied {@code java.lang.constant.DirectMethodHandleDesc}.
                 *
                 * @param value The {@code java.lang.constant.DirectMethodHandleDesc} to resolve.
                 * @return An {@code java.lang.constant.MethodTypeDesc} representing the invocation type.
                 */
                Object invocationType(Object value);
            }

            /**
             * A dispatcher to represent {@code java.lang.constant.DirectMethodHandleDesc}.
             */
            @JavaDispatcher.Proxied("java.lang.constant.DirectMethodHandleDesc")
            interface OfDirectMethodHandleDesc extends Dispatcher {

                /**
                 * Resolves the type of method handle for the supplied method handle description.
                 *
                 * @param value The {@code java.lang.constant.DirectMethodHandleDesc} to resolve.
                 * @return The type of the handle.
                 */
                int refKind(Object value);

                /**
                 * Resolves the method name of the supplied direct method handle.
                 *
                 * @param value The {@code java.lang.constant.DirectMethodHandleDesc} to resolve.
                 * @return The handle's method name.
                 */
                String methodName(Object value);

                /**
                 * Resolves a {@code java.lang.constant.ClassDesc} representing the owner of a direct method handle description.
                 *
                 * @param value The {@code java.lang.constant.DirectMethodHandleDesc} to resolve.
                 * @return A {@code java.lang.constant.ClassDesc} describing the handle's owner.
                 */
                Object owner(Object value);

                /**
                 * Resolves the lookup descriptor of the supplied direct method handle description.
                 *
                 * @param value The {@code java.lang.constant.DirectMethodHandleDesc} to resolve.
                 * @return A descriptor of the supplied direct method handle's lookup.
                 */
                String lookupDescriptor(Object value);

                /**
                 * A dispatcher to represent {@code java.lang.constant.DirectMethodHandleDesc$Kind}.
                 */
                @JavaDispatcher.Proxied("java.lang.constant.DirectMethodHandleDesc$Kind")
                interface ForKind {

                    /**
                     * Resolves a {@code java.lang.constant.DirectMethodHandleDesc$Kind} from an identifier.
                     *
                     * @param identifier  The identifier to resolve.
                     * @param isInterface {@code true} if the handle invokes an interface type.
                     * @return The identifier's {@code java.lang.constant.DirectMethodHandleDesc$Kind}.
                     */
                    @JavaDispatcher.IsStatic
                    Object valueOf(int identifier, boolean isInterface);
                }
            }

            /**
             * A dispatcher to represent {@code java.lang.constant.DynamicConstantDesc}.
             */
            @JavaDispatcher.Proxied("java.lang.constant.DynamicConstantDesc")
            interface OfDynamicConstantDesc extends Dispatcher {

                /**
                 * Resolves a {@code java.lang.constant.DynamicConstantDesc} for a canonical description of the constant.
                 *
                 * @param bootstrap    A {@code java.lang.constant.DirectMethodHandleDesc} describing the boostrap method of the dynamic constant.
                 * @param constantName The constant's name.
                 * @param type         A {@code java.lang.constant.ClassDesc} describing the constant's type.
                 * @param argument     Descriptions of the dynamic constant's arguments.
                 * @return A {@code java.lang.constant.DynamicConstantDesc} for the supplied arguments.
                 */
                @JavaDispatcher.IsStatic
                Object ofCanonical(@JavaDispatcher.Proxied("java.lang.constant.DirectMethodHandleDesc") Object bootstrap, String constantName, @JavaDispatcher.Proxied("java.lang.constant.ClassDesc") Object type, @JavaDispatcher.Proxied("java.lang.constant.ConstantDesc") Object[] argument);

                /**
                 * Resolves a {@code java.lang.constant.DynamicConstantDesc}'s arguments.
                 *
                 * @param value The {@code java.lang.constant.DynamicConstantDesc} to resolve.
                 * @return An array of {@code java.lang.constant.ConstantDesc} describing the arguments of the supplied dynamic constant description.
                 */
                Object[] bootstrapArgs(Object value);

                /**
                 * Resolves the dynamic constant description's name.
                 *
                 * @param value The {@code java.lang.constant.DynamicConstantDesc} to resolve.
                 * @return The dynamic constant description's name.
                 */
                String constantName(Object value);

                /**
                 * Resolves a {@code java.lang.constant.ClassDesc} for the dynamic constant's type.
                 *
                 * @param value The {@code java.lang.constant.DynamicConstantDesc} to resolve.
                 * @return A {@code java.lang.constant.ClassDesc} describing the constant's type.
                 */
                Object constantType(Object value);

                /**
                 * Resolves a {@code java.lang.constant.DirectMethodHandleDesc} representing the dynamic constant's bootstrap method.
                 *
                 * @param value The {@code java.lang.constant.DynamicConstantDesc} to resolve.
                 * @return A {@code java.lang.constant.DirectMethodHandleDesc} representing the dynamic constant's bootstrap method.
                 */
                Object bootstrapMethod(Object value);
            }
        }
    }

    /**
     * Represents a {@code java.lang.invoke.MethodType} object.
     */
    class MethodType implements JavaConstant {

        /**
         * A dispatcher for extracting information from a {@code java.lang.invoke.MethodType} instance.
         */
        private static final Dispatcher DISPATCHER = doPrivileged(JavaDispatcher.of(Dispatcher.class));

        /**
         * The return type of this method type.
         */
        private final TypeDescription returnType;

        /**
         * The parameter types of this method type.
         */
        private final List<? extends TypeDescription> parameterTypes;

        /**
         * Creates a method type for the given types.
         *
         * @param returnType     The return type of the method type.
         * @param parameterTypes The parameter types of the method type.
         */
        protected MethodType(TypeDescription returnType, List<? extends TypeDescription> parameterTypes) {
            this.returnType = returnType;
            this.parameterTypes = parameterTypes;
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

        public static MethodType ofAsm(TypePool typePool, Type methodType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofLoaded(Object methodType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType of(Class<?> returnType, Class<?>... parameterType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType of(TypeDescription returnType, TypeDescription... parameterType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType of(TypeDescription returnType, List<? extends TypeDescription> parameterTypes) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType of(Method method) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType of(Constructor<?> constructor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType of(MethodDescription methodDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofSignature(Method method) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofSignature(Constructor<?> constructor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofSignature(MethodDescription methodDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofSetter(Field field) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming declaring type for type member.")
        public static MethodType ofSetter(FieldDescription fieldDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofGetter(Field field) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming declaring type for type member.")
        public static MethodType ofGetter(FieldDescription fieldDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofConstant(Object instance) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofConstant(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodType ofConstant(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getReturnType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getParameterTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getDescriptor() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Object toDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public <T> T accept(Visitor<T> visitor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getTypeDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public StackManipulation toStackManipulation() {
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
         * A dispatcher for extracting information from a {@code java.lang.invoke.MethodType} instance.
         */
        @JavaDispatcher.Proxied("java.lang.invoke.MethodType")
        protected interface Dispatcher {

            /**
             * Extracts the return type of the supplied method type.
             *
             * @param methodType An instance of {@code java.lang.invoke.MethodType}.
             * @return The return type that is described by the supplied instance.
             */
            Class<?> returnType(Object methodType);

            /**
             * Extracts the parameter types of the supplied method type.
             *
             * @param methodType An instance of {@code java.lang.invoke.MethodType}.
             * @return The parameter types that are described by the supplied instance.
             */
            Class<?>[] parameterArray(Object methodType);
        }
    }

    /**
     * Represents a {@code java.lang.invoke.MethodHandle} object. Note that constant {@code MethodHandle}s cannot
     * be represented within the constant pool of a Java class and can therefore not be represented as an instance of
     * this representation order.
     */
    class MethodHandle implements JavaConstant {

        /**
         * A dispatcher to interact with {@code java.lang.invoke.MethodHandleInfo}.
         */
        protected static final MethodHandleInfo METHOD_HANDLE_INFO = doPrivileged(JavaDispatcher.of(MethodHandleInfo.class));

        /**
         * A dispatcher to interact with {@code java.lang.invoke.MethodType}.
         */
        protected static final MethodType METHOD_TYPE = doPrivileged(JavaDispatcher.of(MethodType.class));

        /**
         * A dispatcher to interact with {@code java.lang.invoke.MethodHandles}.
         */
        protected static final MethodHandles METHOD_HANDLES = doPrivileged(JavaDispatcher.of(MethodHandles.class));

        /**
         * A dispatcher to interact with {@code java.lang.invoke.MethodHandles$Lookup}.
         */
        protected static final MethodHandles.Lookup METHOD_HANDLES_LOOKUP = doPrivileged(JavaDispatcher.of(MethodHandles.Lookup.class));

        /**
         * The handle type that is represented by this instance.
         */
        private final HandleType handleType;

        /**
         * The owner type that is represented by this instance.
         */
        private final TypeDescription ownerType;

        /**
         * The name that is represented by this instance.
         */
        private final String name;

        /**
         * The return type that is represented by this instance.
         */
        private final TypeDescription returnType;

        /**
         * The parameter types that is represented by this instance.
         */
        private final List<? extends TypeDescription> parameterTypes;

        /**
         * Creates a method handle representation.
         *
         * @param handleType     The handle type that is represented by this instance.
         * @param ownerType      The owner type that is represented by this instance.
         * @param name           The name that is represented by this instance.
         * @param returnType     The return type that is represented by this instance.
         * @param parameterTypes The parameter types that is represented by this instance.
         */
        public MethodHandle(HandleType handleType, TypeDescription ownerType, String name, TypeDescription returnType, List<? extends TypeDescription> parameterTypes) {
            this.handleType = handleType;
            this.ownerType = ownerType;
            this.name = name;
            this.returnType = returnType;
            this.parameterTypes = parameterTypes;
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

        public static MethodHandle ofAsm(TypePool typePool, Handle handle) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle ofLoaded(Object methodHandle) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle ofLoaded(Object methodHandle, Object lookup) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle of(Method method) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle of(Constructor<?> constructor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle of(MethodDescription.InDefinedShape methodDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle ofSpecial(Method method, Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle ofSpecial(MethodDescription.InDefinedShape methodDescription, TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle ofGetter(Field field) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle ofGetter(FieldDescription.InDefinedShape fieldDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle ofSetter(Field field) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static MethodHandle ofSetter(FieldDescription.InDefinedShape fieldDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Class<?> lookupType(Object callerClassLookup) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Object toDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public <T> T accept(Visitor<T> visitor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getTypeDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public StackManipulation toStackManipulation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public HandleType getHandleType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getOwnerType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getReturnType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getParameterTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getDescriptor() {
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
         * A representation of a method handle's type.
         */
        public enum HandleType {

            /**
             * A handle representing an invokevirtual invocation.
             */
            INVOKE_VIRTUAL(Opcodes.H_INVOKEVIRTUAL, false),
            /**
             * A handle representing an invokestatic invocation.
             */
            INVOKE_STATIC(Opcodes.H_INVOKESTATIC, false),
            /**
             * A handle representing an invokespecial invocation for a non-constructor.
             */
            INVOKE_SPECIAL(Opcodes.H_INVOKESPECIAL, false),
            /**
             * A handle representing an invokeinterface invocation.
             */
            INVOKE_INTERFACE(Opcodes.H_INVOKEINTERFACE, false),
            /**
             * A handle representing an invokespecial invocation for a constructor.
             */
            INVOKE_SPECIAL_CONSTRUCTOR(Opcodes.H_NEWINVOKESPECIAL, false),
            /**
             * A handle representing a write of a non-static field invocation.
             */
            PUT_FIELD(Opcodes.H_PUTFIELD, true),
            /**
             * A handle representing a read of a non-static field invocation.
             */
            GET_FIELD(Opcodes.H_GETFIELD, true),
            /**
             * A handle representing a write of a static field invocation.
             */
            PUT_STATIC_FIELD(Opcodes.H_PUTSTATIC, true),
            /**
             * A handle representing a read of a static field invocation.
             */
            GET_STATIC_FIELD(Opcodes.H_GETSTATIC, true);

            /**
             * The represented identifier.
             */
            private final int identifier;

            /**
             * {@code} true if this handle type represents a field handle.
             */
            private final boolean field;

            /**
             * Creates a new handle type.
             *
             * @param identifier The represented identifier.
             * @param field      {@code} true if this handle type represents a field handle.
             */
            HandleType(int identifier, boolean field) {
                this.identifier = identifier;
                this.field = field;
            }

            protected static HandleType of(MethodDescription.InDefinedShape methodDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected static HandleType of(int identifier) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected static HandleType ofSpecial(MethodDescription.InDefinedShape methodDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected static HandleType ofGetter(FieldDescription.InDefinedShape fieldDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            protected static HandleType ofSetter(FieldDescription.InDefinedShape fieldDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public int getIdentifier() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isField() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A dispatcher to interact with {@code java.lang.invoke.MethodHandleInfo}.
         */
        @JavaDispatcher.Proxied("java.lang.invoke.MethodHandleInfo")
        protected interface MethodHandleInfo {

            /**
             * Returns the name of the method handle info.
             *
             * @param value The {@code java.lang.invoke.MethodHandleInfo} to resolve.
             * @return The name of the method handle info.
             */
            String getName(Object value);

            /**
             * Returns the declaring type of the method handle info.
             *
             * @param value The {@code java.lang.invoke.MethodHandleInfo} to resolve.
             * @return The declaring type of the method handle info.
             */
            Class<?> getDeclaringClass(Object value);

            /**
             * Returns the reference kind of the method handle info.
             *
             * @param value The {@code java.lang.invoke.MethodHandleInfo} to resolve.
             * @return The reference kind of the method handle info.
             */
            int getReferenceKind(Object value);

            /**
             * Returns the {@code java.lang.invoke.MethodType} of the method handle info.
             *
             * @param value The {@code java.lang.invoke.MethodHandleInfo} to resolve.
             * @return The {@code java.lang.invoke.MethodType} of the method handle info.
             */
            Object getMethodType(Object value);

            /**
             * Returns the {@code java.lang.invoke.MethodHandleInfo} of the provided method handle. This method
             * was available on Java 7 but replaced by a lookup-based method in Java 8 and later.
             *
             * @param handle The {@code java.lang.invoke.MethodHandle} to resolve.
             * @return A {@code java.lang.invoke.MethodHandleInfo} to describe the supplied method handle.
             */
            @JavaDispatcher.IsConstructor
            Object revealDirect(@JavaDispatcher.Proxied("java.lang.invoke.MethodHandle") Object handle);
        }

        /**
         * A dispatcher to interact with {@code java.lang.invoke.MethodType}.
         */
        @JavaDispatcher.Proxied("java.lang.invoke.MethodType")
        protected interface MethodType {

            /**
             * Resolves a method type's return type.
             *
             * @param value The {@code java.lang.invoke.MethodType} to resolve.
             * @return The method type's return type.
             */
            Class<?> returnType(Object value);

            /**
             * Resolves a method type's parameter type.
             *
             * @param value The {@code java.lang.invoke.MethodType} to resolve.
             * @return The method type's parameter types.
             */
            Class<?>[] parameterArray(Object value);
        }

        /**
         * A dispatcher to interact with {@code java.lang.invoke.MethodHandles}.
         */
        @JavaDispatcher.Proxied("java.lang.invoke.MethodHandles")
        protected interface MethodHandles {

            /**
             * Resolves the public {@code java.lang.invoke.MethodHandles$Lookup}.
             *
             * @return The public {@code java.lang.invoke.MethodHandles$Lookup}.
             */
            @JavaDispatcher.IsStatic
            Object publicLookup();

            /**
             * A dispatcher to interact with {@code java.lang.invoke.MethodHandles$Lookup}.
             */
            @JavaDispatcher.Proxied("java.lang.invoke.MethodHandles$Lookup")
            interface Lookup {

                /**
                 * Resolves the lookup type for a given lookup instance.
                 *
                 * @param value The {@code java.lang.invoke.MethodHandles$Lookup} to resolve.
                 * @return The lookup's lookup class.
                 */
                Class<?> lookupClass(Object value);

                /**
                 * Reveals the {@code java.lang.invoke.MethodHandleInfo} for the supplied method handle.
                 *
                 * @param value  The {@code java.lang.invoke.MethodHandles$Lookup} to use for resolving the supplied handle
                 * @param handle The {@code java.lang.invoke.MethodHandle} to resolve.
                 * @return A {@code java.lang.invoke.MethodHandleInfo} representing the supplied method handle.
                 */
                Object revealDirect(Object value, @JavaDispatcher.Proxied("java.lang.invoke.MethodHandle") Object handle);
            }
        }
    }

    /**
     * Represents a dynamically resolved constant pool entry of a class file. This feature is supported for class files in version 11 and newer.
     */
    class Dynamic implements JavaConstant {

        /**
         * The default name of a dynamic constant.
         */
        public static final String DEFAULT_NAME = "_";

        /**
         * The name of the dynamic constant.
         */
        private final String name;

        /**
         * A description of the represented value's type.
         */
        private final TypeDescription typeDescription;

        /**
         * A handle representation of the bootstrap method.
         */
        private final MethodHandle bootstrap;

        /**
         * A list of the arguments to the dynamic constant.
         */
        private final List<JavaConstant> arguments;

        /**
         * Creates a dynamic resolved constant.
         *
         * @param name            The name of the dynamic constant.
         * @param typeDescription A description of the represented value's type.
         * @param bootstrap       A handle representation of the bootstrap method.
         * @param arguments       A list of the arguments to the dynamic constant.
         */
        public Dynamic(String name, TypeDescription typeDescription, MethodHandle bootstrap, List<JavaConstant> arguments) {
            this.name = name;
            this.typeDescription = typeDescription;
            this.bootstrap = bootstrap;
            this.arguments = arguments;
        }

        public static Dynamic ofAsm(TypePool typePool, ConstantDynamic constantDynamic) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofNullConstant() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofPrimitiveType(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofPrimitiveType(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofEnumeration(Enum<?> enumeration) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofEnumeration(EnumerationDescription enumerationDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofField(Field field) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofField(FieldDescription.InDefinedShape fieldDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofInvocation(Method method, Object... constant) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofInvocation(Method method, List<?> constants) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofInvocation(Constructor<?> constructor, Object... constant) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofInvocation(Constructor<?> constructor, List<?> constants) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofInvocation(MethodDescription.InDefinedShape methodDescription, Object... constant) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic ofInvocation(MethodDescription.InDefinedShape methodDescription, List<?> constants) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofVarHandle(Field field) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofVarHandle(FieldDescription.InDefinedShape fieldDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofArrayVarHandle(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static JavaConstant ofArrayVarHandle(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic bootstrap(String name, Method method, Object... constant) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic bootstrap(String name, Method method, List<?> constants) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic bootstrap(String name, Constructor<?> constructor, Object... constant) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic bootstrap(String name, Constructor<?> constructor, List<?> constants) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic bootstrap(String name, MethodDescription.InDefinedShape bootstrapMethod, Object... constant) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Dynamic bootstrap(String name, MethodDescription.InDefinedShape bootstrap, List<?> arguments) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodHandle getBootstrap() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public List<JavaConstant> getArguments() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public JavaConstant withType(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public JavaConstant withType(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Object toDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public <T> T accept(Visitor<T> visitor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getTypeDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public StackManipulation toStackManipulation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public int hashCode() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean equals(@MaybeNull Object object) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
