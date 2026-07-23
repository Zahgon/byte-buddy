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
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.implementation.bytecode.Duplication;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.TypeCreation;
import net.bytebuddy.implementation.bytecode.constant.TextConstant;
import net.bytebuddy.implementation.bytecode.member.FieldAccess;
import net.bytebuddy.implementation.bytecode.member.MethodInvocation;
import net.bytebuddy.implementation.bytecode.member.MethodReturn;
import net.bytebuddy.implementation.bytecode.member.MethodVariableAccess;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.matcher.ElementMatchers;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import java.util.ArrayList;
import java.util.List;
import static net.bytebuddy.matcher.ElementMatchers.isConstructor;
import static net.bytebuddy.matcher.ElementMatchers.isStatic;
import static net.bytebuddy.matcher.ElementMatchers.isToString;
import static net.bytebuddy.matcher.ElementMatchers.none;
import static net.bytebuddy.matcher.ElementMatchers.not;

/**
 * An implementation of {@link Object#toString()} that concatenates the {@link String} representation of all fields that are declared by a class.
 */
@HashCodeAndEqualsPlugin.Enhance
public class ToStringMethod implements Implementation {

    /**
     * The {@link StringBuilder#StringBuilder(String)} constructor.
     */
    private static final MethodDescription.InDefinedShape STRING_BUILDER_CONSTRUCTOR = TypeDescription.ForLoadedType.of(StringBuilder.class).getDeclaredMethods().filter(isConstructor().and(ElementMatchers.takesArguments(String.class))).getOnly();

    /**
     * The {@link StringBuilder#toString()} method.
     */
    private static final MethodDescription.InDefinedShape TO_STRING = TypeDescription.ForLoadedType.of(StringBuilder.class).getDeclaredMethods().filter(isToString()).getOnly();

    /**
     * A resolver for the prefix of a {@link String} representation.
     */
    private final PrefixResolver prefixResolver;

    /**
     * A token that is added between the prefix and the first field value.
     */
    private final String start;

    /**
     * A token that is added after the last field value.
     */
    private final String end;

    /**
     * A token that is added between two field values.
     */
    private final String separator;

    /**
     * A token that is added between a field's name and its value.
     */
    private final String definer;

    /**
     * A filter that determines what fields to ignore.
     */
    private final ElementMatcher.Junction<? super FieldDescription.InDefinedShape> ignored;

    /**
     * Creates a new {@code toString} implementation.
     *
     * @param prefixResolver A resolver for the prefix of a {@link String} representation.
     */
    protected ToStringMethod(PrefixResolver prefixResolver) {
        this(prefixResolver, "{", "}", ", ", "=", none());
    }

    /**
     * Creates a new {@code toString} implementation.
     *
     * @param prefixResolver A resolver for the prefix of a {@link String} representation.
     * @param start          A token that is added between the prefix and the first field value.
     * @param end            A token that is added after the last field value.
     * @param separator      A token that is added between two field values.
     * @param definer        A token that is added between a field's name and its value.
     * @param ignored        A filter that determines what fields to ignore.
     */
    private ToStringMethod(PrefixResolver prefixResolver, String start, String end, String separator, String definer, ElementMatcher.Junction<? super FieldDescription.InDefinedShape> ignored) {
        this.prefixResolver = prefixResolver;
        this.start = start;
        this.end = end;
        this.separator = separator;
        this.definer = definer;
        this.ignored = ignored;
    }

    public static ToStringMethod prefixedByFullyQualifiedClassName() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ToStringMethod prefixedByCanonicalClassName() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ToStringMethod prefixedBySimpleClassName() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ToStringMethod prefixedBy(String prefix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ToStringMethod prefixedBy(PrefixResolver prefixResolver) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public ToStringMethod withIgnoredFields(ElementMatcher<? super FieldDescription.InDefinedShape> ignored) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public Implementation withTokens(String start, String end, String separator, String definer) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public InstrumentedType prepare(InstrumentedType instrumentedType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public Appender appender(Target implementationTarget) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * An appender to implement {@link ToStringMethod}.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class Appender implements ByteCodeAppender {

        /**
         * The prefix to use.
         */
        private final String prefix;

        /**
         * A token that is added between the prefix and the first field value.
         */
        private final String start;

        /**
         * A token that is added after the last field value.
         */
        private final String end;

        /**
         * A token that is added between two field values.
         */
        private final String separator;

        /**
         * A token that is added between a field's name and its value.
         */
        private final String definer;

        /**
         * The list of fields to include in the {@link Object#toString()} implementation.
         */
        private final List<? extends FieldDescription.InDefinedShape> fieldDescriptions;

        /**
         * Creates a new appender.
         *
         * @param prefix            The prefix to use.
         * @param start             A token that is added between the prefix and the first field value.
         * @param end               A token that is added after the last field value.
         * @param separator         A token that is added between two field values.
         * @param definer           A token that is added between a field's name and its value.
         * @param fieldDescriptions The list of fields to include in the {@link Object#toString()} implementation.
         */
        protected Appender(String prefix, String start, String end, String separator, String definer, List<? extends FieldDescription.InDefinedShape> fieldDescriptions) {
            this.prefix = prefix;
            this.start = start;
            this.end = end;
            this.separator = separator;
            this.definer = definer;
            this.fieldDescriptions = fieldDescriptions;
        }

        public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A prefix resolver is responsible for providing a value that is prepended to a {@link Object#toString()} implementation.
     */
    public interface PrefixResolver {

        /**
         * Resolves the prefixed value.
         *
         * @param instrumentedType The instrumented type.
         * @return The value to be prefixed.
         */
        @MaybeNull
        String resolve(TypeDescription instrumentedType);

        /**
         * Default implementations for a prefix resolver.
         */
        enum Default implements PrefixResolver {

            /**
             * A prefix resolver for the instrumented type's fully qualified class name.
             */
            FULLY_QUALIFIED_CLASS_NAME {

                public String resolve(TypeDescription instrumentedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * A prefix resolver for the instrumented type's fully qualified class name.
             */
            CANONICAL_CLASS_NAME {

                @MaybeNull
                public String resolve(TypeDescription instrumentedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * A prefix resolver for the instrumented type's simple class name.
             */
            SIMPLE_CLASS_NAME {

                public String resolve(TypeDescription instrumentedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

        }

        /**
         * A prefix resolver that returns a fixed value.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ForFixedValue implements PrefixResolver {

            /**
             * The prefix to prepend.
             */
            private final String prefix;

            /**
             * Creates a new prefix resolver that returns a fixed value.
             *
             * @param prefix The prefix to prepend.
             */
            protected ForFixedValue(String prefix) {
                this.prefix = prefix;
            }

            public String resolve(TypeDescription instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A value consumer that is responsible for adding a field value to the string creating {@link StringBuilder}.
     */
    protected enum ValueConsumer implements StackManipulation {

        /**
         * A value consumer for a {@code boolean} value.
         */
        BOOLEAN {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code char} value.
         */
        CHARACTER {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for an {@code int} value.
         */
        INTEGER {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code long} value.
         */
        LONG {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code float} value.
         */
        FLOAT {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code double} value.
         */
        DOUBLE {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@link String} value.
         */
        STRING {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@link CharSequence} value.
         */
        CHARACTER_SEQUENCE {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a reference type.
         */
        OBJECT {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code boolean} array type.
         */
        BOOLEAN_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code byte} array type.
         */
        BYTE_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code short} array type.
         */
        SHORT_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code char} array type.
         */
        CHARACTER_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for an {@code int} array type.
         */
        INTEGER_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code long} array type.
         */
        LONG_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code float} array type.
         */
        FLOAT_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a {@code double} array type.
         */
        DOUBLE_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a reference array type.
         */
        REFERENCE_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ,
        /**
         * A value consumer for a nested array type.
         */
        NESTED_ARRAY {

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
        ;

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        protected static StackManipulation of(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isValid() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
