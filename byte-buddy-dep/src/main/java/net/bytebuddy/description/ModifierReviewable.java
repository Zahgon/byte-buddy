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
package net.bytebuddy.description;

import net.bytebuddy.description.modifier.EnumerationState;
import net.bytebuddy.description.modifier.FieldManifestation;
import net.bytebuddy.description.modifier.FieldPersistence;
import net.bytebuddy.description.modifier.Mandate;
import net.bytebuddy.description.modifier.MethodManifestation;
import net.bytebuddy.description.modifier.MethodStrictness;
import net.bytebuddy.description.modifier.Openness;
import net.bytebuddy.description.modifier.Ownership;
import net.bytebuddy.description.modifier.ParameterManifestation;
import net.bytebuddy.description.modifier.ProvisioningState;
import net.bytebuddy.description.modifier.RequiredPhase;
import net.bytebuddy.description.modifier.SynchronizationState;
import net.bytebuddy.description.modifier.SyntheticState;
import net.bytebuddy.description.modifier.Transitivity;
import net.bytebuddy.description.modifier.TypeManifestation;
import net.bytebuddy.description.modifier.Visibility;
import org.objectweb.asm.Opcodes;

/**
 * Implementations of this interface can be described in terms of a Java modifier.
 */
public interface ModifierReviewable {

    /**
     * Representation of the default modifier.
     */
    int EMPTY_MASK = 0;

    /**
     * Returns the modifier that is described by this object.
     *
     * @return The modifier that is described by this object.
     */
    int getModifiers();

    /**
     * Specifies if the modifier described by this object is {@code final}.
     *
     * @return {@code true} if the modifier described by this object is {@code final}.
     */
    boolean isFinal();

    /**
     * Specifies if the modifier described by this object is synthetic.
     *
     * @return {@code true} if the modifier described by this object is synthetic.
     */
    boolean isSynthetic();

    /**
     * Returns this objects synthetic state.
     *
     * @return This objects synthetic state.
     */
    SyntheticState getSyntheticState();

    /**
     * A modifier reviewable for a {@link ByteCodeElement}, i.e. a type, a field or a method.
     */
    interface OfByteCodeElement extends ModifierReviewable {

        /**
         * Specifies if the modifier described by this object is {@code public}.
         *
         * @return {@code true} if the modifier described by this object is {@code public}.
         */
        boolean isPublic();

        /**
         * Specifies if the modifier described by this object is {@code protected}.
         *
         * @return {@code true} if the modifier described by this object is {@code protected}.
         */
        boolean isProtected();

        /**
         * Specifies if the modifier described by this object is package private.
         *
         * @return {@code true} if the modifier described by this object is package private.
         */
        boolean isPackagePrivate();

        /**
         * Specifies if the modifier described by this object is {@code private}.
         *
         * @return {@code true} if the modifier described by this object is {@code private}.
         */
        boolean isPrivate();

        /**
         * Specifies if the modifier described by this object is {@code static}.
         *
         * @return {@code true} if the modifier described by this object is {@code static}.
         */
        boolean isStatic();

        /**
         * Specifies if the modifier described by this object represents the deprecated flag.
         *
         * @return {@code true} if the modifier described by this object represents the deprecated flag.
         */
        boolean isDeprecated();

        /**
         * Return's this byte code element's ownership.
         *
         * @return This byte code element's ownership.
         */
        Ownership getOwnership();

        /**
         * Returns this byte code element's visibility.
         *
         * @return This byte code element's visibility.
         */
        Visibility getVisibility();
    }

    /**
     * A modifier reviewable for a byte code element that can be abstract, i.e. a {@link net.bytebuddy.description.type.TypeDescription}
     * or a {@link net.bytebuddy.description.method.MethodDescription}.
     */
    interface OfAbstraction extends OfByteCodeElement {

        /**
         * Specifies if the modifier described by this object is {@code abstract}.
         *
         * @return {@code true} if the modifier described by this object is {@code abstract}.
         */
        boolean isAbstract();
    }

    /**
     * A modifier reviewable for a byte code element that can represent an enumeration, i.e. a {@link net.bytebuddy.description.field.FieldDescription}
     * that holds an enumeration value or a {@link net.bytebuddy.description.type.TypeDescription} that represents an enumeration.
     */
    interface OfEnumeration extends OfByteCodeElement {

        /**
         * Specifies if the modifier described by this object represents the enum flag.
         *
         * @return {@code true} if the modifier described by this object represents the enum flag.
         */
        boolean isEnum();

        /**
         * Returns this byte code element's enumeration state.
         *
         * @return This byte code element's enumeration state.
         */
        EnumerationState getEnumerationState();
    }

    /**
     * A modifier reviewable for elements that can be mandated.
     */
    interface OfMandatable extends ModifierReviewable {

        /**
         * Specifies if the modifier described by this object is mandated.
         *
         * @return {@code true} if the modifier described by this object is mandated.
         */
        boolean isMandated();

        /**
         * Returns the mandate of this instance.
         *
         * @return The mandate of this instance.
         */
        Mandate getMandate();
    }

    /**
     * A modifier reviewable for a {@link net.bytebuddy.description.type.TypeDescription}.
     */
    interface ForTypeDefinition extends OfAbstraction, OfEnumeration {

        /**
         * Specifies if the modifier described by this object represents the interface flag.
         *
         * @return {@code true} if the modifier described by this object represents the interface flag.
         */
        boolean isInterface();

        /**
         * Specifies if the modifier described by this object represents the annotation flag.
         *
         * @return {@code true} if the modifier described by this object represents the annotation flag.
         */
        boolean isAnnotation();

        /**
         * Returns this type's manifestation.
         *
         * @return This type's manifestation.
         */
        TypeManifestation getTypeManifestation();
    }

    /**
     * A modifier reviewable for a {@link net.bytebuddy.description.field.FieldDescription}.
     */
    interface ForFieldDescription extends OfEnumeration {

        /**
         * Specifies if the modifier described by this object represents the volatile flag.
         *
         * @return {@code true} if the modifier described by this object represents the volatile flag.
         */
        boolean isVolatile();

        /**
         * Specifies if the modifier described by this object represents the transient flag.
         *
         * @return {@code true} if the modifier described by this object represents the transient flag.
         */
        boolean isTransient();

        /**
         * Returns this field's manifestation.
         *
         * @return This field's manifestation.
         */
        FieldManifestation getFieldManifestation();

        /**
         * Returns this field's persistence.
         *
         * @return This field's persistence.
         */
        FieldPersistence getFieldPersistence();
    }

    /**
     * A modifier reviewable for a {@link net.bytebuddy.description.method.MethodDescription}.
     */
    interface ForMethodDescription extends OfAbstraction {

        /**
         * Specifies if the modifier described by this object is {@code synchronized}.
         *
         * @return {@code true} if the modifier described by this object is {@code synchronized}.
         */
        boolean isSynchronized();

        /**
         * Specifies if the modifier described by this object represents the var args flag.
         *
         * @return {@code true} if the modifier described by this object represents the var args flag.
         */
        boolean isVarArgs();

        /**
         * Specifies if the modifier described by this object is {@code native}.
         *
         * @return {@code true} if the modifier described by this object is {@code native}.
         */
        boolean isNative();

        /**
         * Specifies if the modifier described by this object represents the bridge flag.
         *
         * @return {@code true} if the modifier described by this object represents the bridge flag
         */
        boolean isBridge();

        /**
         * Specifies if the modifier described by this object is {@code strictfp}.
         *
         * @return {@code true} if the modifier described by this object is {@code strictfp}.
         */
        boolean isStrict();

        /**
         * Returns this method's synchronization state.
         *
         * @return This method's synchronization state.
         */
        SynchronizationState getSynchronizationState();

        /**
         * Returns this method's strictness in floating-point computation.
         *
         * @return This method's strictness in floating-point computation.
         */
        MethodStrictness getMethodStrictness();

        /**
         * Returns this method's manifestation.
         *
         * @return This method's manifestation.
         */
        MethodManifestation getMethodManifestation();
    }

    /**
     * A modifier reviewable for a {@link net.bytebuddy.description.method.ParameterDescription}.
     */
    interface ForParameterDescription extends OfMandatable {

        /**
         * Returns this parameter's manifestation.
         *
         * @return This parameter's manifestation.
         */
        ParameterManifestation getParameterManifestation();

        /**
         * Returns this parameter's provisioning state.
         *
         * @return This parameter's provisioning state.
         */
        ProvisioningState getProvisioningState();
    }

    /**
     * Declares modifiers as they can be observed on a Java module.
     */
    interface ForModuleDescription extends ModifierReviewable {

        /**
         * Returns {@code true} if the module is open.
         *
         * @return {@code true} if the module is open.
         */
        boolean isOpen();

        /**
         * Returns the openness of this module.
         *
         * @return A description of the openness of this module.
         */
        Openness getOpenness();
    }

    /**
     * Declares modifiers as they can be observed on a module requirement declaration.
     */
    interface ForModuleRequirement extends OfMandatable {

        /**
         * Returns {@code true} if the module requirement is transitive.
         *
         * @return {@code true} if the module requirement is transitive.
         */
        boolean isTransitive();

        /**
         * Returns {@code true} if the module requirement is during the static phase only.
         *
         * @return {@code true} if the module requirement is during the static phase only.
         */
        boolean isStaticPhase();

        /**
         * Returns the transitivity of this module requirement.
         *
         * @return The transitivity of this module requirement.
         */
        Transitivity getTransitivity();

        /**
         * Returns the phase in which this module requirement is relevant.
         *
         * @return The phase in which this module requirement is relevant.
         */
        RequiredPhase getRequiredPhase();
    }

    /**
     * An abstract base implementation of a {@link ModifierReviewable} class.
     */
    abstract class AbstractBase implements ForTypeDefinition, ForFieldDescription, ForMethodDescription, ForParameterDescription, ForModuleDescription, ForModuleRequirement {

        public boolean isAbstract() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isFinal() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isStatic() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isPublic() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isProtected() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isPackagePrivate() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isPrivate() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isNative() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isSynchronized() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isStrict() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isMandated() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isSynthetic() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isBridge() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isDeprecated() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAnnotation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isEnum() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInterface() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isTransient() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isVolatile() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isVarArgs() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isOpen() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isStaticPhase() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isTransitive() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public SyntheticState getSyntheticState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Mandate getMandate() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Visibility getVisibility() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Ownership getOwnership() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public EnumerationState getEnumerationState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeManifestation getTypeManifestation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public FieldManifestation getFieldManifestation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public FieldPersistence getFieldPersistence() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public SynchronizationState getSynchronizationState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodManifestation getMethodManifestation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodStrictness getMethodStrictness() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ParameterManifestation getParameterManifestation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ProvisioningState getProvisioningState() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Openness getOpenness() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Transitivity getTransitivity() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public RequiredPhase getRequiredPhase() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Checks if a mask is matched by this instance.
         *
         * @param mask The mask to check.
         * @return {@code true} if the mask is matched.
         */
        private boolean matchesMask(int mask) {
            return (getModifiers() & mask) == mask;
        }
    }
}
