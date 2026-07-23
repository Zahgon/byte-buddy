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
package net.bytebuddy.implementation.bytecode.assign.reference;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.assign.Assigner;
import net.bytebuddy.implementation.bytecode.assign.TypeCasting;
import net.bytebuddy.utility.QueueFactory;
import java.util.Collections;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

/**
 * <p>
 * An assigner implementation that considers generic type assignability.
 * </p>
 * <p>
 * <b>Important</b>: This implementation does not currently support method variables and their type inference.
 * </p>
 */
public enum GenericTypeAwareAssigner implements Assigner {

    /**
     * The singleton instance.
     */
    INSTANCE;

    public StackManipulation assign(TypeDescription.Generic source, TypeDescription.Generic target, Typing typing) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * A visitor for generic types that determines assignability of such types.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class IsAssignableToVisitor implements TypeDescription.Generic.Visitor<Boolean> {

        /**
         * The type to which another type is being assigned.
         */
        private final TypeDescription.Generic typeDescription;

        /**
         * {@code true} if the assignment is polymorphic.
         */
        private final boolean polymorphic;

        /**
         * Creates a new visitor to determine assignability of the supplied type.
         *
         * @param typeDescription The type to which another type is being assigned.
         */
        public IsAssignableToVisitor(TypeDescription.Generic typeDescription) {
            this(typeDescription, true);
        }

        /**
         * Creates a new visitor to determine assignability of the supplied type.
         *
         * @param typeDescription The type to which another type is being assigned.
         * @param polymorphic     {@code true} if the assignment is polymorphic.
         */
        protected IsAssignableToVisitor(TypeDescription.Generic typeDescription, boolean polymorphic) {
            this.typeDescription = typeDescription;
            this.polymorphic = polymorphic;
        }

        public Boolean onGenericArray(TypeDescription.Generic genericArray) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Boolean onWildcard(TypeDescription.Generic wildcard) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Boolean onParameterizedType(TypeDescription.Generic parameterizedType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Boolean onTypeVariable(TypeDescription.Generic typeVariable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Boolean onNonGenericType(TypeDescription.Generic typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * An implementation of a assignability visitor that is applicable for any non-wildcard type.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected abstract static class OfManifestType implements TypeDescription.Generic.Visitor<Boolean> {

            /**
             * The type being assigned to another type.
             */
            protected final TypeDescription.Generic typeDescription;

            /**
             * {@code true} if the assignment is polymorphic.
             */
            protected final boolean polymorphic;

            /**
             * Creates a new visitor for a manifest type.
             *
             * @param typeDescription The type being assigned to another type.
             * @param polymorphic     {@code true} if the assignment is polymorphic.
             */
            protected OfManifestType(TypeDescription.Generic typeDescription, boolean polymorphic) {
                this.typeDescription = typeDescription;
                this.polymorphic = polymorphic;
            }

            public Boolean onWildcard(TypeDescription.Generic wildcard) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Boolean onTypeVariable(TypeDescription.Generic typeVariable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A visitor for determining assignability of a type in a type hierarchy, i.e. a non-generic or parameterized type.
         */
        protected abstract static class OfSimpleType extends OfManifestType {

            /**
             * Creates a new visitor.
             *
             * @param typeDescription The type being assigned to another type.
             * @param polymorphic     {@code true} if the assignment is polymorphic.
             */
            protected OfSimpleType(TypeDescription.Generic typeDescription, boolean polymorphic) {
                super(typeDescription, polymorphic);
            }

            public Boolean onParameterizedType(TypeDescription.Generic parameterizedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Boolean onNonGenericType(TypeDescription.Generic typeDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A visitor for determining assignability of a generic array type.
         */
        protected static class OfGenericArray extends OfManifestType {

            /**
             * Creates a new visitor.
             *
             * @param typeDescription The type being assigned to another type.
             * @param polymorphic     {@code true} if the assignment is polymorphic.
             */
            protected OfGenericArray(TypeDescription.Generic typeDescription, boolean polymorphic) {
                super(typeDescription, polymorphic);
            }

            @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
            public Boolean onGenericArray(TypeDescription.Generic genericArray) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Boolean onParameterizedType(TypeDescription.Generic parameterizedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Boolean onNonGenericType(TypeDescription.Generic typeDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A visitor to determine the assignability of a wildcard type.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected static class OfWildcard implements TypeDescription.Generic.Visitor<Boolean> {

            /**
             * The wildcard type being assigned to another type.
             */
            private final TypeDescription.Generic wildcard;

            /**
             * Creates a visitor for a wildcard type assignment.
             *
             * @param wildcard The wildcard type being assigned to another type.
             */
            protected OfWildcard(TypeDescription.Generic wildcard) {
                this.wildcard = wildcard;
            }

            public Boolean onGenericArray(TypeDescription.Generic genericArray) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Boolean onWildcard(TypeDescription.Generic wildcard) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Boolean onParameterizedType(TypeDescription.Generic parameterizedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Boolean onTypeVariable(TypeDescription.Generic typeVariable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Boolean onNonGenericType(TypeDescription.Generic typeDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A visitor for determining the assignability of a parameterized type.
         */
        protected static class OfParameterizedType extends OfSimpleType {

            /**
             * Creates a new visitor.
             *
             * @param typeDescription The type being assigned to another type.
             * @param polymorphic     {@code true} if the assignment is polymorphic.
             */
            protected OfParameterizedType(TypeDescription.Generic typeDescription, boolean polymorphic) {
                super(typeDescription, polymorphic);
            }

            public Boolean onGenericArray(TypeDescription.Generic genericArray) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A visitor for determining assignability of a non-generic type.
         */
        protected static class OfNonGenericType extends OfSimpleType {

            /**
             * Creates a new visitor.
             *
             * @param typeDescription The type being assigned to another type.
             * @param polymorphic     {@code true} if the assignment is polymorphic.
             */
            protected OfNonGenericType(TypeDescription.Generic typeDescription, boolean polymorphic) {
                super(typeDescription, polymorphic);
            }

            public Boolean onGenericArray(TypeDescription.Generic genericArray) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }
}
