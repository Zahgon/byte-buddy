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
import net.bytebuddy.build.SafeVarargsPlugin;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.type.TypeDefinition;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.StackSize;
import net.bytebuddy.implementation.bytecode.assign.InstanceCheck;
import net.bytebuddy.implementation.bytecode.assign.TypeCasting;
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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import static net.bytebuddy.matcher.ElementMatchers.isEquals;
import static net.bytebuddy.matcher.ElementMatchers.isStatic;
import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.none;
import static net.bytebuddy.matcher.ElementMatchers.not;

/**
 * An implementation of {@link Object#equals(Object)} that takes a class's declared fields into consideration. Equality is resolved by comparing two
 * instances of the same or a compatible class field by field where reference fields must either both be {@code null} or where the field value of
 * the instance upon which the method is invoked returns {@code true} upon calling the value's {@code equals} method. For arrays, the corresponding
 * utilities of {@link java.util.Arrays} are used.
 */
@HashCodeAndEqualsPlugin.Enhance
public class EqualsMethod implements Implementation {

    /**
     * The {@link Object#equals(Object)} method.
     */
    private static final MethodDescription.InDefinedShape EQUALS = TypeDescription.ForLoadedType.of(Object.class).getDeclaredMethods().filter(isEquals()).getOnly();

    /**
     * The baseline equality to check.
     */
    private final SuperClassCheck superClassCheck;

    /**
     * The instance type compatibility check.
     */
    private final TypeCompatibilityCheck typeCompatibilityCheck;

    /**
     * A matcher to filter fields that should not be used for a equality resolution.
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
     * The comparator to apply for ordering fields.
     */
    private final Comparator<? super FieldDescription.InDefinedShape> comparator;

    /**
     * Creates a new equals method implementation.
     *
     * @param superClassCheck The baseline equality to check.
     */
    protected EqualsMethod(SuperClassCheck superClassCheck) {
        this(superClassCheck, TypeCompatibilityCheck.EXACT, none(), none(), none(), NaturalOrderComparator.INSTANCE);
    }

    /**
     * Creates a new equals method implementation.
     *
     * @param superClassCheck        The baseline equality to check.
     * @param typeCompatibilityCheck The instance type compatibility check.
     * @param ignored                A matcher to filter fields that should not be used for a equality resolution.
     * @param nonNullable            A matcher to determine fields of a reference type that cannot be {@code null}.
     * @param identity               A matcher to determine that a field should be considered by its identity.
     * @param comparator             The comparator to apply for ordering fields.
     */
    private EqualsMethod(SuperClassCheck superClassCheck, TypeCompatibilityCheck typeCompatibilityCheck, ElementMatcher.Junction<? super FieldDescription.InDefinedShape> ignored, ElementMatcher.Junction<? super FieldDescription.InDefinedShape> nonNullable, ElementMatcher.Junction<? super FieldDescription.InDefinedShape> identity, Comparator<? super FieldDescription.InDefinedShape> comparator) {
        this.superClassCheck = superClassCheck;
        this.typeCompatibilityCheck = typeCompatibilityCheck;
        this.ignored = ignored;
        this.nonNullable = nonNullable;
        this.identity = identity;
        this.comparator = comparator;
    }

    public static EqualsMethod requiringSuperClassEquality() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static EqualsMethod isolated() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EqualsMethod withIgnoredFields(ElementMatcher<? super FieldDescription.InDefinedShape> ignored) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EqualsMethod withNonNullableFields(ElementMatcher<? super FieldDescription.InDefinedShape> nonNullable) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EqualsMethod withIdentityFields(ElementMatcher<? super FieldDescription.InDefinedShape> identity) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EqualsMethod withPrimitiveTypedFieldsFirst() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EqualsMethod withEnumerationTypedFieldsFirst() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EqualsMethod withPrimitiveWrapperTypedFieldsFirst() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EqualsMethod withStringTypedFieldsFirst() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    // In absence of @SafeVarargs
    @SuppressWarnings("unchecked")
    public EqualsMethod withFieldOrder(Comparator<? super FieldDescription.InDefinedShape> comparator) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public EqualsMethod withSubclassEquality() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public InstrumentedType prepare(InstrumentedType instrumentedType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public ByteCodeAppender appender(Target implementationTarget) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Checks the equality contract against the super class.
     */
    protected enum SuperClassCheck {

        /**
         * Does not perform any super class check.
         */
        DISABLED {

            @Override
            protected StackManipulation resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * Invokes the super class's {@link Object#equals(Object)} method.
         */
        ENABLED {

            @Override
            protected StackManipulation resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        /**
         * Resolves a stack manipulation for the required super class check.
         *
         * @param instrumentedType The instrumented type.
         * @return A stack manipulation that implements the specified check.
         */
        protected abstract StackManipulation resolve(TypeDescription instrumentedType);
    }

    /**
     * Checks the overall type of the provided argument.
     */
    protected enum TypeCompatibilityCheck {

        /**
         * Requires an exact type match.
         */
        EXACT {

            @Override
            public StackManipulation resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * Requires a subtype relationship.
         */
        SUBCLASS {

            @Override
            protected StackManipulation resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        /**
         * The {@link Object#getClass()} method.
         */
        protected static final MethodDescription.InDefinedShape GET_CLASS = TypeDescription.ForLoadedType.of(Object.class).getDeclaredMethods().filter(named("getClass")).getOnly();

        /**
         * Resolves a stack manipulation for the required type compatibility check.
         *
         * @param instrumentedType The instrumented type.
         * @return A stack manipulation that implements the specified check.
         */
        protected abstract StackManipulation resolve(TypeDescription instrumentedType);
    }

    /**
     * Guards a field value against a potential {@code null} value.
     */
    protected interface NullValueGuard {

        /**
         * Returns a stack manipulation to apply before computing equality.
         *
         * @return A stack manipulation to apply before computing equality.
         */
        StackManipulation before();

        /**
         * Returns a stack manipulation to apply after computing equality.
         *
         * @return A stack manipulation to apply after computing equality.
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
         * A null value guard that expects a reference type and that skips the comparison if both values are {@code null} but returns if
         * the invoked instance's field value is {@code null} but not the compared instance's value.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class UsingJump implements NullValueGuard {

            /**
             * The instrumented method.
             */
            private final MethodDescription instrumentedMethod;

            /**
             * The label to jump to if the first value is {@code null} whereas the second value is not {@code null}.
             */
            private final Label firstValueNull;

            /**
             * The label to jump to if the second value is {@code null}.
             */
            private final Label secondValueNull;

            /**
             * A label indicating the end of the null-guarding block.
             */
            private final Label endOfBlock;

            /**
             * Creates a new null value guard using a jump instruction for {@code null} values.
             *
             * @param instrumentedMethod The instrumented method.
             */
            protected UsingJump(MethodDescription instrumentedMethod) {
                this.instrumentedMethod = instrumentedMethod;
                firstValueNull = new Label();
                secondValueNull = new Label();
                endOfBlock = new Label();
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
             * The stack manipulation to apply before the equality computation.
             */
            @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
            protected class BeforeInstruction extends StackManipulation.AbstractBase {

                public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * The stack manipulation to apply after the equality computation.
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
     * A value comparator is responsible to compare to values of a given type.
     */
    protected enum ValueComparator implements StackManipulation {

        /**
         * A comparator for a {@code long} value.
         */
        LONG {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for a {@code float} value.
         */
        FLOAT {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for a {@code double} value.
         */
        DOUBLE {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for a {@code boolean[]} value.
         */
        BOOLEAN_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for a {@code byte[]} value.
         */
        BYTE_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for a {@code short[]} value.
         */
        SHORT_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for a {@code char[]} value.
         */
        CHARACTER_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for an {@code int[]} value.
         */
        INTEGER_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for a {@code long[]} value.
         */
        LONG_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A comparator for a {@code float[]} value.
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
     * A byte code appender to implement the {@link EqualsMethod}.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class Appender implements ByteCodeAppender {

        /**
         * The instrumented type.
         */
        private final TypeDescription instrumentedType;

        /**
         * The baseline stack manipulation.
         */
        private final StackManipulation baseline;

        /**
         * A list of fields to use for the comparison.
         */
        private final List<FieldDescription.InDefinedShape> fieldDescriptions;

        /**
         * A matcher to determine fields of a reference type that cannot be {@code null}.
         */
        private final ElementMatcher<? super FieldDescription.InDefinedShape> nonNullable;

        /**
         * A matcher to determine fields of a reference type that cannot be {@code null}.
         */
        private final ElementMatcher<? super FieldDescription.InDefinedShape> identity;

        /**
         * Creates a new appender.
         *
         * @param instrumentedType  The instrumented type.
         * @param baseline          The baseline stack manipulation.
         * @param fieldDescriptions A list of fields to use for the comparison.
         * @param nonNullable       A matcher to determine fields of a reference type that cannot be {@code null}.
         * @param identity          A matcher to determine that a field should be considered by its identity.
         */
        protected Appender(TypeDescription instrumentedType, StackManipulation baseline, List<FieldDescription.InDefinedShape> fieldDescriptions, ElementMatcher<? super FieldDescription.InDefinedShape> nonNullable, ElementMatcher<? super FieldDescription.InDefinedShape> identity) {
            this.instrumentedType = instrumentedType;
            this.baseline = baseline;
            this.fieldDescriptions = fieldDescriptions;
            this.nonNullable = nonNullable;
            this.identity = identity;
        }

        public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A conditional return aborts the equality computation if a given condition was reached.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class ConditionalReturn extends StackManipulation.AbstractBase {

        /**
         * The conditional jump instruction upon which the return is not triggered.
         */
        private final int jumpCondition;

        /**
         * The opcode for the value being returned.
         */
        private final int value;

        /**
         * Creates a conditional return for a value of {@code false}.
         *
         * @param jumpCondition The opcode upon which the return is not triggered.
         */
        protected ConditionalReturn(int jumpCondition) {
            this(jumpCondition, Opcodes.ICONST_0);
        }

        /**
         * Creates a conditional return.
         *
         * @param jumpCondition The opcode upon which the return is not triggered.
         * @param value         The opcode for the value being returned.
         */
        private ConditionalReturn(int jumpCondition, int value) {
            this.jumpCondition = jumpCondition;
            this.value = value;
        }

        protected static ConditionalReturn onZeroInteger() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected static ConditionalReturn onNonZeroInteger() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected static ConditionalReturn onNullValue() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected static ConditionalReturn onNonIdentity() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected static ConditionalReturn onIdentity() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected static ConditionalReturn onNonEqualInteger() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected StackManipulation returningTrue() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A comparator that retains the natural order.
     */
    protected enum NaturalOrderComparator implements Comparator<FieldDescription.InDefinedShape> {

        /**
         * The singleton instance.
         */
        INSTANCE;

        public int compare(FieldDescription.InDefinedShape left, FieldDescription.InDefinedShape right) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A comparator that sorts fields by a type property.
     */
    protected enum TypePropertyComparator implements Comparator<FieldDescription.InDefinedShape> {

        /**
         * Weights primitive types before non-primitive types.
         */
        FOR_PRIMITIVE_TYPES {

            @Override
            protected boolean resolve(TypeDefinition typeDefinition) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * Weights enumeration types before non-enumeration types.
         */
        FOR_ENUMERATION_TYPES {

            @Override
            protected boolean resolve(TypeDefinition typeDefinition) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * Weights {@link String} types first.
         */
        FOR_STRING_TYPES {

            @Override
            protected boolean resolve(TypeDefinition typeDefinition) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * Weights primitive wrapper types first.
         */
        FOR_PRIMITIVE_WRAPPER_TYPES {

            @Override
            protected boolean resolve(TypeDefinition typeDefinition) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        public int compare(FieldDescription.InDefinedShape left, FieldDescription.InDefinedShape right) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Resolves a type property.
         *
         * @param typeDefinition The type to resolve the property for.
         * @return {@code true} if the type property is resolved.
         */
        protected abstract boolean resolve(TypeDefinition typeDefinition);
    }

    /**
     * A compound comparator that compares the values of multiple fields.
     */
    @HashCodeAndEqualsPlugin.Enhance
    @SuppressFBWarnings(value = "SE_COMPARATOR_SHOULD_BE_SERIALIZABLE", justification = "Not used within a serializable instance")
    protected static class CompoundComparator implements Comparator<FieldDescription.InDefinedShape> {

        /**
         * All comparators to be applied in the application order.
         */
        private final List<Comparator<? super FieldDescription.InDefinedShape>> comparators;

        /**
         * Creates a compound comparator.
         *
         * @param comparator All comparators to be applied in the application order.
         */
        @SafeVarargsPlugin.Enhance
        // In absence of @SafeVarargs
        @SuppressWarnings("unchecked")
        protected CompoundComparator(Comparator<? super FieldDescription.InDefinedShape>... comparator) {
            this(Arrays.asList(comparator));
        }

        /**
         * Creates a compound comparator.
         *
         * @param comparators All comparators to be applied in the application order.
         */
        protected CompoundComparator(List<? extends Comparator<? super FieldDescription.InDefinedShape>> comparators) {
            this.comparators = new ArrayList<Comparator<? super FieldDescription.InDefinedShape>>();
            for (Comparator<? super FieldDescription.InDefinedShape> comparator : comparators) {
                if (comparator instanceof CompoundComparator) {
                    this.comparators.addAll(((CompoundComparator) comparator).comparators);
                } else if (!(comparator instanceof NaturalOrderComparator)) {
                    this.comparators.add(comparator);
                }
            }
        }

        public int compare(FieldDescription.InDefinedShape left, FieldDescription.InDefinedShape right) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
