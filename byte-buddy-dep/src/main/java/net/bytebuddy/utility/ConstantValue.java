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

import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.enumeration.EnumerationDescription;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.constant.ClassConstant;
import net.bytebuddy.implementation.bytecode.constant.IntegerConstant;
import net.bytebuddy.implementation.bytecode.member.FieldAccess;
import net.bytebuddy.utility.nullability.MaybeNull;

/**
 * Represents a value that can be represented as a constant expression or constant pool value.
 */
public interface ConstantValue {

    /**
     * Returns a description of the type of this constant.
     *
     * @return A description of the type of this constant.
     */
    TypeDescription getTypeDescription();

    /**
     * Returns a stack manipulation loading this value.
     *
     * @return A stack manipulation loading this value.
     */
    StackManipulation toStackManipulation();

    /**
     * A simple representation of a constant value.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Simple implements ConstantValue {

        /**
         * A stack manipulation that loads a constant.
         */
        private final StackManipulation stackManipulation;

        /**
         * The description of the constant value's type.
         */
        private final TypeDescription typeDescription;

        /**
         * Creates a simple constant value.
         *
         * @param stackManipulation A stack manipulation that loads a constant.
         * @param typeDescription   The description of the constant value's type.
         */
        protected Simple(StackManipulation stackManipulation, TypeDescription typeDescription) {
            this.stackManipulation = stackManipulation;
            this.typeDescription = typeDescription;
        }

        public static ConstantValue wrap(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public static ConstantValue wrapOrNull(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getTypeDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public StackManipulation toStackManipulation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
