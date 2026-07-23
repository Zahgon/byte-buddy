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
package net.bytebuddy.dynamic;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.build.SafeVarargsPlugin;
import net.bytebuddy.description.annotation.AnnotationList;
import net.bytebuddy.description.annotation.AnnotationValue;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.method.ParameterList;
import net.bytebuddy.description.modifier.ModifierContributor;
import net.bytebuddy.description.type.TypeDefinition;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.utility.nullability.MaybeNull;
import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.none;

/**
 * A transformer is responsible for transforming an object into a compatible instance of the same type.
 *
 * @param <T> The type of the instance being transformed.
 */
public interface Transformer<T> {

    /**
     * Transforms the supplied target.
     *
     * @param instrumentedType The instrumented type that declares the target being transformed.
     * @param target           The target entity that is being transformed.
     * @return The transformed instance.
     */
    T transform(TypeDescription instrumentedType, T target);

    /**
     * A non-operational transformer that returns the received instance.
     */
    enum NoOp implements Transformer<Object> {

        /**
         * The singleton instance.
         */
        INSTANCE;

        @SuppressWarnings("unchecked")
        public static <T> Transformer<T> make() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Object transform(TypeDescription instrumentedType, Object target) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A transformer for a field that delegates to another transformer that transforms a {@link net.bytebuddy.description.field.FieldDescription.Token}.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class ForField implements Transformer<FieldDescription> {

        /**
         * The token transformer to apply to a transformed field.
         */
        private final Transformer<FieldDescription.Token> transformer;

        /**
         * Creates a new simple field transformer.
         *
         * @param transformer The token transformer to apply to a transformed field.
         */
        public ForField(Transformer<FieldDescription.Token> transformer) {
            this.transformer = transformer;
        }

        public static Transformer<FieldDescription> withModifiers(ModifierContributor.ForField... modifierContributor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Transformer<FieldDescription> withModifiers(List<? extends ModifierContributor.ForField> modifierContributors) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming declaring type for type member.")
        public FieldDescription transform(TypeDescription instrumentedType, FieldDescription fieldDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A transformer for a field's modifiers.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected static class FieldModifierTransformer implements Transformer<FieldDescription.Token> {

            /**
             * The resolver to apply for transforming the modifiers of a field.
             */
            private final ModifierContributor.Resolver<ModifierContributor.ForField> resolver;

            /**
             * Creates a new field token modifier for transforming a field's modifiers.
             *
             * @param resolver The resolver to apply for transforming the modifiers of a field.
             */
            protected FieldModifierTransformer(ModifierContributor.Resolver<ModifierContributor.ForField> resolver) {
                this.resolver = resolver;
            }

            public FieldDescription.Token transform(TypeDescription instrumentedType, FieldDescription.Token target) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An implementation of a transformed field.
         */
        protected static class TransformedField extends FieldDescription.AbstractBase {

            /**
             * The instrumented type for which this field is transformed.
             */
            private final TypeDescription instrumentedType;

            /**
             * The field's declaring type.
             */
            private final TypeDefinition declaringType;

            /**
             * A field token representing the transformed field.
             */
            private final FieldDescription.Token token;

            /**
             * The field's defined shape.
             */
            private final FieldDescription.InDefinedShape fieldDescription;

            /**
             * Creates a new transformed field.
             *
             * @param instrumentedType The instrumented type for which this field is transformed.
             * @param declaringType    The field's declaring type.
             * @param token            A field token representing the transformed field.
             * @param fieldDescription The field's defined shape.
             */
            protected TransformedField(TypeDescription instrumentedType, TypeDefinition declaringType, Token token, InDefinedShape fieldDescription) {
                this.instrumentedType = instrumentedType;
                this.declaringType = declaringType;
                this.token = token;
                this.fieldDescription = fieldDescription;
            }

            public TypeDescription.Generic getType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AnnotationList getDeclaredAnnotations() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Nonnull
            public TypeDefinition getDeclaringType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public int getModifiers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public InDefinedShape asDefined() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A transformer for a field that delegates to another transformer that transforms a {@link net.bytebuddy.description.method.MethodDescription.Token}.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class ForMethod implements Transformer<MethodDescription> {

        /**
         * The transformer to be applied.
         */
        private final Transformer<MethodDescription.Token> transformer;

        /**
         * Creates a new transforming method transformer.
         *
         * @param transformer The transformer to be applied.
         */
        public ForMethod(Transformer<MethodDescription.Token> transformer) {
            this.transformer = transformer;
        }

        public static Transformer<MethodDescription> withModifiers(ModifierContributor.ForMethod... modifierContributor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Transformer<MethodDescription> withModifiers(List<? extends ModifierContributor.ForMethod> modifierContributors) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodDescription transform(TypeDescription instrumentedType, MethodDescription methodDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A transformer for a method's modifiers.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected static class MethodModifierTransformer implements Transformer<MethodDescription.Token> {

            /**
             * The resolver to apply onto the method's modifiers.
             */
            private final ModifierContributor.Resolver<ModifierContributor.ForMethod> resolver;

            /**
             * Creates a new modifier transformation.
             *
             * @param resolver The resolver to apply onto the method's modifiers.
             */
            protected MethodModifierTransformer(ModifierContributor.Resolver<ModifierContributor.ForMethod> resolver) {
                this.resolver = resolver;
            }

            public MethodDescription.Token transform(TypeDescription instrumentedType, MethodDescription.Token target) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * The transformed method.
         */
        protected static class TransformedMethod extends MethodDescription.AbstractBase {

            /**
             * The instrumented type for which this method is transformed.
             */
            private final TypeDescription instrumentedType;

            /**
             * The method's declaring type.
             */
            private final TypeDefinition declaringType;

            /**
             * The method representing the transformed method.
             */
            private final MethodDescription.Token token;

            /**
             * The defined shape of the transformed method.
             */
            private final MethodDescription.InDefinedShape methodDescription;

            /**
             * Creates a new transformed method.
             *
             * @param instrumentedType  The instrumented type for which this method is transformed.
             * @param declaringType     The method's declaring type.
             * @param token             The method representing the transformed method.
             * @param methodDescription The defined shape of the transformed method.
             */
            protected TransformedMethod(TypeDescription instrumentedType, TypeDefinition declaringType, Token token, InDefinedShape methodDescription) {
                this.instrumentedType = instrumentedType;
                this.declaringType = declaringType;
                this.token = token;
                this.methodDescription = methodDescription;
            }

            public TypeList.Generic getTypeVariables() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription.Generic getReturnType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ParameterList<?> getParameters() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getExceptionTypes() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public AnnotationList getDeclaredAnnotations() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getInternalName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Nonnull
            public TypeDefinition getDeclaringType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public int getModifiers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public AnnotationValue<?, ?> getDefaultValue() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public InDefinedShape asDefined() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription.Generic getReceiverType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A parameter list representing the transformed method's parameters.
             */
            protected class TransformedParameterList extends ParameterList.AbstractBase<ParameterDescription> {

                public ParameterDescription get(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int size() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A transformed method's parameter.
             */
            protected class TransformedParameter extends ParameterDescription.AbstractBase {

                /**
                 * The index of the transformed method.
                 */
                private final int index;

                /**
                 * The token representing the transformed method parameter's properties.
                 */
                private final ParameterDescription.Token parameterToken;

                /**
                 * Creates a transformed parameter.
                 *
                 * @param index          The index of the transformed method.
                 * @param parameterToken The token representing the transformed method parameter's properties.
                 */
                protected TransformedParameter(int index, ParameterDescription.Token parameterToken) {
                    this.index = index;
                    this.parameterToken = parameterToken;
                }

                public TypeDescription.Generic getType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public MethodDescription getDeclaringMethod() {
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

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public InDefinedShape asDefined() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A visitor that attaches type variables based on the transformed method's type variables and the instrumented type. Binding type
             * variables directly for this method is not possible as type variables are already resolved for the instrumented type such
             * that it is required to bind variables for the instrumented type directly.
             */
            @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
            protected class AttachmentVisitor extends TypeDescription.Generic.Visitor.Substitutor.WithoutTypeSubstitution {

                public TypeDescription.Generic onTypeVariable(TypeDescription.Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * A compound transformer.
     *
     * @param <S> The type of the transformed instance.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Compound<S> implements Transformer<S> {

        /**
         * The list of transformers to apply in their application order.
         */
        private final List<Transformer<S>> transformers;

        /**
         * Creates a new compound transformer.
         *
         * @param transformer The list of transformers to apply in their application order.
         */
        @SafeVarargsPlugin.Enhance
        // In absence of @SafeVarargs
        @SuppressWarnings("unchecked")
        public Compound(Transformer<S>... transformer) {
            this(Arrays.asList(transformer));
        }

        /**
         * Creates a new compound transformer.
         *
         * @param transformers The list of transformers to apply in their application order.
         */
        public Compound(List<? extends Transformer<S>> transformers) {
            this.transformers = new ArrayList<Transformer<S>>();
            for (Transformer<S> transformer : transformers) {
                if (transformer instanceof Compound) {
                    this.transformers.addAll(((Compound<S>) transformer).transformers);
                } else if (!(transformer instanceof NoOp)) {
                    this.transformers.add(transformer);
                }
            }
        }

        public S transform(TypeDescription instrumentedType, S target) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
