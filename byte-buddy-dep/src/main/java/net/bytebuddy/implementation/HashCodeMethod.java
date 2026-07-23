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
package net.bytebuddy.implementation;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.type.TypeDefinition;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.implementation.bytecode.Addition;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.implementation.bytecode.Multiplication;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.StackSize;
import net.bytebuddy.implementation.bytecode.constant.ClassConstant;
import net.bytebuddy.implementation.bytecode.constant.IntegerConstant;
import net.bytebuddy.implementation.bytecode.member.FieldAccess;
import net.bytebuddy.implementation.bytecode.member.MethodInvocation;
import net.bytebuddy.implementation.bytecode.member.MethodReturn;
import net.bytebuddy.implementation.bytecode.member.MethodVariableAccess;
import net.bytebuddy.matcher.ElementMatcher;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static net.bytebuddy.matcher.ElementMatchers.isHashCode;
import static net.bytebuddy.matcher.ElementMatchers.isStatic;
import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.none;
import static net.bytebuddy.matcher.ElementMatchers.not;
import static net.bytebuddy.matcher.ElementMatchers.takesArguments;

/**
 * An implementation of {@link Object#hashCode()} that takes a class's declared fields into consideration. A hash code is computed by transforming
 * primitive field types to an {@code int} value and by summing those values up starting from a given offset after multiplying any previous value
 * with a multiplier. Reference values are checked against {@code null} values unless specified otherwise.
 */
@HashCodeAndEqualsPlugin.Enhance
public class HashCodeMethod implements Implementation {

    /**
     * The default offset which should be a prime number.
     */
    private static final int DEFAULT_OFFSET = 17;

    /**
     * The default multiplier for each value before adding a field's hash code value which should be a prime number.
     */
    private static final int DEFAULT_MULTIPLIER = 31;

    /**
     * The {@link Object#hashCode()} method.
     */
    private static final MethodDescription.InDefinedShape HASH_CODE = TypeDescription.ForLoadedType.of(Object.class).getDeclaredMethods().filter(isHashCode()).getOnly();

    /**
     * The {@link Object#getClass()} method.
     */
    private static final MethodDescription.InDefinedShape GET_CLASS = TypeDescription.ForLoadedType.of(Object.class).getDeclaredMethods().filter(named("getClass").and(takesArguments(0))).getOnly();

    /**
     * The hash code's offset provider.
     */
    private final OffsetProvider offsetProvider;

    /**
     * A multiplier for each value before adding a field's hash code value.
     */
    private final int multiplier;

    /**
     * A matcher to filter fields that should not be used for a hash codes computation.
     */
    private final ElementMatcher.Junction<? super FieldDescription.InDefinedShape> ignored;

    /**
     * A matcher to determine fields of a reference type that cannot be {@code null}.
     */
    private final ElementMatcher.Junction<? super FieldDescription.InDefinedShape> nonNullable;

    /**
     * A matcher to determine that a field should be considered by its identity.
     */
    private final ElementMatcher.Junction<? super FieldDescription.InDefinedShape> identity;

    /**
     * Creates a new hash code method implementation.
     *
     * @param offsetProvider The hash code's offset provider.
     */
    protected HashCodeMethod(OffsetProvider offsetProvider) {
        this(offsetProvider, DEFAULT_MULTIPLIER, none(), none(), none());
    }

    /**
     * Creates a new hash code method implementation.
     *
     * @param offsetProvider The hash code's offset provider.
     * @param multiplier     A multiplier for each value before adding a field's hash code value
     * @param ignored        A matcher to filter fields that should not be used for a hash codes computation.
     * @param nonNullable    A matcher to determine fields of a reference type that cannot be {@code null}.
     * @param identity       A matcher to determine that a field should be considered by its identity.
     */
    private HashCodeMethod(OffsetProvider offsetProvider, int multiplier, ElementMatcher.Junction<? super FieldDescription.InDefinedShape> ignored, ElementMatcher.Junction<? super FieldDescription.InDefinedShape> nonNullable, ElementMatcher.Junction<? super FieldDescription.InDefinedShape> identity) {
        this.offsetProvider = offsetProvider;
        this.multiplier = multiplier;
        this.ignored = ignored;
        this.nonNullable = nonNullable;
        this.identity = identity;
    }

    public static HashCodeMethod usingSuperClassOffset() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static HashCodeMethod usingTypeHashOffset(boolean dynamic) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static HashCodeMethod usingDefaultOffset() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static HashCodeMethod usingOffset(int value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public HashCodeMethod withIgnoredFields(ElementMatcher<? super FieldDescription.InDefinedShape> ignored) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public HashCodeMethod withNonNullableFields(ElementMatcher<? super FieldDescription.InDefinedShape> nonNullable) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public HashCodeMethod withIdentityFields(ElementMatcher<? super FieldDescription.InDefinedShape> identity) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public HashCodeMethod withMultiplier(int multiplier) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public InstrumentedType prepare(InstrumentedType instrumentedType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public ByteCodeAppender appender(Target implementationTarget) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * An offset provider is responsible for supplying the initial hash code.
     */
    protected interface OffsetProvider {

        /**
         * Resolves this offset provider for a given instrumented type.
         *
         * @param instrumentedType The instrumented type.
         * @return A stack manipulation that loads the initial hash code onto the operand stack.
         */
        StackManipulation resolve(TypeDescription instrumentedType);

        /**
         * An offset provider that supplies a fixed value.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ForFixedValue implements OffsetProvider {

            /**
             * The value to load onto the operand stack.
             */
            private final int value;

            /**
             * Creates a new offset provider for a fixed value.
             *
             * @param value The value to load onto the operand stack.
             */
            protected ForFixedValue(int value) {
                this.value = value;
            }

            public StackManipulation resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An offset provider that invokes the super class's {@link Object#hashCode()} implementation.
         */
        enum ForSuperMethodCall implements OffsetProvider {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public StackManipulation resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An offset provider that uses the instrumented type's class constant's hash code.
         */
        enum ForStaticTypeHash implements OffsetProvider {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public StackManipulation resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An offset provider that uses the instance's class's hash code.
         */
        enum ForDynamicTypeHash implements OffsetProvider {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public StackManipulation resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A guard against {@code null} values for fields with reference types.
     */
    protected interface NullValueGuard {

        /**
         * Returns a stack manipulation to apply before computing a hash value.
         *
         * @return A stack manipulation to apply before computing a hash value.
         */
        StackManipulation before();

        /**
         * Returns a stack manipulation to apply after computing a hash value.
         *
         * @return A stack manipulation to apply after computing a hash value.
         */
        StackManipulation after();

        /**
         * Returns the required padding for the local variable array to apply this guard.
         *
         * @return The required padding for the local variable array to apply this guard.
         */
        int getRequiredVariablePadding();

        /**
         * A non-operational null value guard.
         */
        enum NoOp implements NullValueGuard {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public StackManipulation before() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackManipulation after() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public int getRequiredVariablePadding() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A null value guard that expects a reference type and that uses a jump if a field value is {@code null}.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class UsingJump implements NullValueGuard {

            /**
             * The instrumented method.
             */
            private final MethodDescription instrumentedMethod;

            /**
             * A label to indicate the target of a jump.
             */
            private final Label label;

            /**
             * Creates a new null value guard using a jump instruction for {@code null} values.
             *
             * @param instrumentedMethod The instrumented method.
             */
            protected UsingJump(MethodDescription instrumentedMethod) {
                this.instrumentedMethod = instrumentedMethod;
                label = new Label();
            }

            public StackManipulation before() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackManipulation after() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public int getRequiredVariablePadding() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * The stack manipulation to apply before the hash value computation.
             */
            @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
            protected class BeforeInstruction extends StackManipulation.AbstractBase {

                public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * The stack manipulation to apply after the hash value computation.
             */
            @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
            protected class AfterInstruction extends StackManipulation.AbstractBase {

                public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * A value transformer that is responsible for resolving a field value to an {@code int} value.
     */
    protected enum ValueTransformer implements StackManipulation {

        /**
         * A transformer for a {@code long} value.
         */
        LONG {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code float} value.
         */
        FLOAT {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code double} value.
         */
        DOUBLE {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code boolean[]} value.
         */
        BOOLEAN_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code byte[]} value.
         */
        BYTE_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code short[]} value.
         */
        SHORT_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code char[]} value.
         */
        CHARACTER_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for an {@code int[]} value.
         */
        INTEGER_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code long[]} value.
         */
        LONG_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code float[]} value.
         */
        FLOAT_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a {@code double[]} value.
         */
        DOUBLE_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a reference array value.
         */
        REFERENCE_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for a nested reference array value.
         */
        NESTED_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A transformer for computing the identity hash code for a reference.
         */
        REFERENCE_IDENTITY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public static StackManipulation of(TypeDefinition typeDefinition) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isValid() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A byte code appender to implement a hash code method.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class Appender implements ByteCodeAppender {

        /**
         * Loads the initial hash code onto the operand stack.
         */
        private final StackManipulation initialValue;

        /**
         * A multiplier for each value before adding a field's hash code value.
         */
        private final int multiplier;

        /**
         * A list of fields to include in the hash code computation.
         */
        private final List<FieldDescription.InDefinedShape> fieldDescriptions;

        /**
         * A matcher to determine fields of a reference type that cannot be {@code null}.
         */
        private final ElementMatcher<? super FieldDescription.InDefinedShape> nonNullable;

        /**
         * A matcher to determine that a field should be considered by its identity.
         */
        private final ElementMatcher<? super FieldDescription.InDefinedShape> identity;

        /**
         * Creates a new appender for implementing a hash code method.
         *
         * @param initialValue      Loads the initial hash code onto the operand stack.
         * @param multiplier        A multiplier for each value before adding a field's hash code value.
         * @param fieldDescriptions A list of fields to include in the hash code computation.
         * @param nonNullable       A matcher to determine fields of a reference type that cannot be {@code null}.
         * @param identity          A matcher to determine that a field should be considered by its identity.
         */
        protected Appender(StackManipulation initialValue, int multiplier, List<FieldDescription.InDefinedShape> fieldDescriptions, ElementMatcher<? super FieldDescription.InDefinedShape> nonNullable, ElementMatcher<? super FieldDescription.InDefinedShape> identity) {
            this.initialValue = initialValue;
            this.multiplier = multiplier;
            this.fieldDescriptions = fieldDescriptions;
            this.nonNullable = nonNullable;
            this.identity = identity;
        }

        public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
