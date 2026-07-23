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
package net.bytebuddy.dynamic.scaffold.inline;

import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.annotation.AnnotationList;
import net.bytebuddy.description.annotation.AnnotationValue;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.method.ParameterList;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.implementation.MethodAccessorFactory;
import net.bytebuddy.implementation.auxiliary.AuxiliaryType;
import net.bytebuddy.implementation.auxiliary.TrivialType;
import net.bytebuddy.utility.CompoundList;
import net.bytebuddy.utility.nullability.AlwaysNull;
import org.objectweb.asm.Opcodes;
import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A method rebase resolver is responsible for mapping methods of an instrumented type to an alternative signature.
 * This way a method can exist in two versions within a class:
 * <ol>
 * <li>The rebased method which represents the original implementation as it is present in a class file.</li>
 * <li>An overridden method which implements user code which is still able to invoke the original, rebased method.</li>
 * </ol>
 */
public interface MethodRebaseResolver {

    /**
     * Checks if a method is eligible for rebasing and resolves this possibly rebased method.
     *
     * @param methodDescription A description of the method to resolve.
     * @return A resolution for the given method.
     */
    Resolution resolve(MethodDescription.InDefinedShape methodDescription);

    /**
     * Returns a (potentially empty) list of auxiliary types that are required by this method rebase resolver.
     *
     * @return A list of auxiliary types that are required by this method rebase resolver.
     */
    List<DynamicType> getAuxiliaryTypes();

    /**
     * Returns a map of all rebasable methods' signature tokens to their resolution.
     *
     * @return A map of all rebasable methods' signature tokens to their resolution.
     */
    Map<MethodDescription.SignatureToken, Resolution> asTokenMap();

    /**
     * A method rebase resolver that preserves any method in its original form.
     */
    enum Disabled implements MethodRebaseResolver {

        /**
         * The singleton instance.
         */
        INSTANCE;

        public Resolution resolve(MethodDescription.InDefinedShape methodDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public List<DynamicType> getAuxiliaryTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Map<MethodDescription.SignatureToken, Resolution> asTokenMap() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A resolution for a method that was checked by a {@link MethodRebaseResolver}.
     */
    interface Resolution {

        /**
         * Checks if this resolution represents a rebased method.
         *
         * @return {@code true} if this resolution requires to rebase a method.
         */
        boolean isRebased();

        /**
         * Returns the resolved method if this resolution represents a rebased method or the original method.
         *
         * @return The resolved method if this resolution represents a rebased method or the original method.
         */
        MethodDescription.InDefinedShape getResolvedMethod();

        /**
         * A rebased method might require additional arguments in order to create a distinct signature.
         *
         * @return A list of parameters that were appended to the rebased method or constructor.
         */
        TypeList getAppendedParameters();

        /**
         * A {@link MethodRebaseResolver.Resolution} of a non-rebased method.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Preserved implements Resolution {

            /**
             * The preserved method.
             */
            private final MethodDescription.InDefinedShape methodDescription;

            /**
             * Creates a new {@link MethodRebaseResolver.Resolution} for
             * a non-rebased method.
             *
             * @param methodDescription The preserved method.
             */
            public Preserved(MethodDescription.InDefinedShape methodDescription) {
                this.methodDescription = methodDescription;
            }

            public boolean isRebased() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape getResolvedMethod() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList getAppendedParameters() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A {@link MethodRebaseResolver.Resolution} of a rebased method.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ForRebasedMethod implements Resolution {

            /**
             * The rebased method.
             */
            private final MethodDescription.InDefinedShape methodDescription;

            /**
             * Creates a resolution for a rebased method.
             *
             * @param methodDescription The rebased method.
             */
            protected ForRebasedMethod(MethodDescription.InDefinedShape methodDescription) {
                this.methodDescription = methodDescription;
            }

            public static Resolution of(TypeDescription instrumentedType, MethodDescription.InDefinedShape methodDescription, MethodNameTransformer methodNameTransformer) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRebased() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape getResolvedMethod() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList getAppendedParameters() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A description of a rebased method.
             */
            protected static class RebasedMethod extends MethodDescription.InDefinedShape.AbstractBase {

                /**
                 * The instrumented type.
                 */
                private final TypeDescription instrumentedType;

                /**
                 * The method that is being rebased.
                 */
                private final InDefinedShape methodDescription;

                /**
                 * The transformer to use for renaming the method.
                 */
                private final MethodNameTransformer methodNameTransformer;

                /**
                 * Creates a new rebased method.
                 *
                 * @param instrumentedType      The instrumented type.
                 * @param methodDescription     The method that is being rebased.
                 * @param methodNameTransformer The transformer to use for renaming the method.
                 */
                protected RebasedMethod(TypeDescription instrumentedType, InDefinedShape methodDescription, MethodNameTransformer methodNameTransformer) {
                    this.instrumentedType = instrumentedType;
                    this.methodDescription = methodDescription;
                    this.methodNameTransformer = methodNameTransformer;
                }

                public TypeDescription.Generic getReturnType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public ParameterList<ParameterDescription.InDefinedShape> getParameters() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getExceptionTypes() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @AlwaysNull
                public AnnotationValue<?, ?> getDefaultValue() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getTypeVariables() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Nonnull
                public TypeDescription getDeclaringType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int getModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getInternalName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A {@link MethodRebaseResolver.Resolution} of a rebased constructor.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class ForRebasedConstructor implements Resolution {

            /**
             * The rebased constructor.
             */
            private final MethodDescription.InDefinedShape methodDescription;

            /**
             * The placeholder type that is prepended to the constructor signature.
             */
            private final TypeDescription placeholderType;

            /**
             * Creates a new resolution for a rebased constructor.
             *
             * @param methodDescription The rebased constructor.
             * @param placeholderType   The placeholder type that is prepended to the constructor signature.
             */
            protected ForRebasedConstructor(MethodDescription.InDefinedShape methodDescription, TypeDescription placeholderType) {
                this.methodDescription = methodDescription;
                this.placeholderType = placeholderType;
            }

            public static Resolution of(MethodDescription.InDefinedShape methodDescription, TypeDescription placeholderType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRebased() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape getResolvedMethod() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList getAppendedParameters() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An description of a rebased constructor.
             */
            protected static class RebasedConstructor extends MethodDescription.InDefinedShape.AbstractBase {

                /**
                 * The constructor that is rebased.
                 */
                private final InDefinedShape methodDescription;

                /**
                 * The placeholder type that is used to distinguish the constructor's signature.
                 */
                private final TypeDescription placeholderType;

                /**
                 * Creates a new rebased constructor.
                 *
                 * @param methodDescription The constructor that is rebased.
                 * @param placeholderType   The placeholder type that is used to distinguish the constructor's signature.
                 */
                protected RebasedConstructor(InDefinedShape methodDescription, TypeDescription placeholderType) {
                    this.methodDescription = methodDescription;
                    this.placeholderType = placeholderType;
                }

                public TypeDescription.Generic getReturnType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public ParameterList<ParameterDescription.InDefinedShape> getParameters() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getExceptionTypes() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @AlwaysNull
                public AnnotationValue<?, ?> getDefaultValue() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getTypeVariables() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Nonnull
                public TypeDescription getDeclaringType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int getModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getInternalName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * A default implementation of a method rebase resolver.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Default implements MethodRebaseResolver {

        /**
         * A mapping of rebased methods to their existing resolutions.
         */
        private final Map<MethodDescription.InDefinedShape, Resolution> resolutions;

        /**
         * A list of dynamic types that need to be appended to the created type in order to allow for the rebasement.
         */
        private final List<DynamicType> dynamicTypes;

        /**
         * Creates a new default method rebased resolver.
         *
         * @param resolutions  A mapping of rebased methods to their existing resolutions.
         * @param dynamicTypes A list of dynamic types that need to be appended to the created type in order to allow for the rebasement.
         */
        protected Default(Map<MethodDescription.InDefinedShape, Resolution> resolutions, List<DynamicType> dynamicTypes) {
            this.resolutions = resolutions;
            this.dynamicTypes = dynamicTypes;
        }

        public static MethodRebaseResolver make(TypeDescription instrumentedType, Set<? extends MethodDescription.SignatureToken> rebaseables, ClassFileVersion classFileVersion, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, MethodNameTransformer methodNameTransformer) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Resolution resolve(MethodDescription.InDefinedShape methodDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public List<DynamicType> getAuxiliaryTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Map<MethodDescription.SignatureToken, Resolution> asTokenMap() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
