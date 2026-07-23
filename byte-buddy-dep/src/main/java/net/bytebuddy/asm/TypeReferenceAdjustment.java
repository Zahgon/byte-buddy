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
package net.bytebuddy.asm;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.field.FieldList;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.pool.TypePool;
import net.bytebuddy.utility.OpenedClassReader;
import net.bytebuddy.utility.nullability.AlwaysNull;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.RecordComponentVisitor;
import org.objectweb.asm.Type;
import org.objectweb.asm.TypePath;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import static net.bytebuddy.matcher.ElementMatchers.none;

/**
 * Adds an attribute value for all inner classes that are referenced by the instrumented type. Adding such attributes
 * is formally required by the Java virtual machine specification but it is not enforced by the verifier. As a result,
 * many alternative JVM languages do not correctly implement the attribute. By adding this visitor, a type's inner
 * class attribute can be repaired or created by registering this visitor wrapper.
 */
@HashCodeAndEqualsPlugin.Enhance
public class TypeReferenceAdjustment extends AsmVisitorWrapper.AbstractBase {

    /**
     * {@code true} if the visitor should throw an exception if a type reference cannot be located.
     */
    private final boolean strict;

    /**
     * A filter for excluding types from type reference analysis.
     */
    private final ElementMatcher.Junction<? super TypeDescription> filter;

    /**
     * Creates a type reference adjustment.
     *
     * @param strict {@code true} if the visitor should throw an exception if a type reference cannot be located.
     * @param filter A filter for excluding types from type reference analysis.
     */
    protected TypeReferenceAdjustment(boolean strict, ElementMatcher.Junction<? super TypeDescription> filter) {
        this.strict = strict;
        this.filter = filter;
    }

    public static TypeReferenceAdjustment strict() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static TypeReferenceAdjustment relaxed() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public TypeReferenceAdjustment filter(ElementMatcher<? super TypeDescription> filter) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public ClassVisitor wrap(TypeDescription instrumentedType, ClassVisitor classVisitor, Implementation.Context implementationContext, TypePool typePool, FieldList<FieldDescription.InDefinedShape> fields, MethodList<?> methods, int writerFlags, int readerFlags) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * A class visitor that collects all type references and all inner class references.
     */
    protected static class TypeReferenceClassVisitor extends ClassVisitor {

        /**
         * Indicates that an annotation is not of interest.
         */
        @AlwaysNull
        private static final AnnotationVisitor IGNORE_ANNOTATION = null;

        /**
         * Indicates that a field is not of interest.
         */
        @AlwaysNull
        private static final FieldVisitor IGNORE_FIELD = null;

        /**
         * Indicates that a method is not of interest.
         */
        @AlwaysNull
        private static final MethodVisitor IGNORE_METHOD = null;

        /**
         * {@code true} if the visitor should throw an exception if a type reference cannot be located.
         */
        private final boolean strict;

        /**
         * A filter for excluding types from type reference analysis.
         */
        private final ElementMatcher<? super TypeDescription> filter;

        /**
         * The type pool to use for locating types.
         */
        private final TypePool typePool;

        /**
         * A set of inner class names that have been observed within the processed class file.
         */
        private final Set<String> observedTypes;

        /**
         * A set of inner class names that were added as inner class attribute values.
         */
        private final Set<String> visitedInnerTypes;

        /**
         * Creates a type reference class visitor.
         *
         * @param classVisitor {@code true} if the visitor should throw an exception if a type reference cannot be located.
         * @param strict       {@code true} if the visitor should throw an exception if a type reference cannot be located.
         * @param filter       A filter for excluding types from type reference analysis.
         * @param typePool     The type pool to use for locating types.
         */
        protected TypeReferenceClassVisitor(ClassVisitor classVisitor, boolean strict, ElementMatcher<? super TypeDescription> filter, TypePool typePool) {
            super(OpenedClassReader.ASM_API, classVisitor);
            this.typePool = typePool;
            this.strict = strict;
            this.filter = filter;
            observedTypes = new HashSet<String>();
            visitedInnerTypes = new HashSet<String>();
        }

        @Override
        public void visit(int version, int modifiers, String internalName, @MaybeNull String genericSignature, @MaybeNull String superClassInternalName, @MaybeNull String[] interfaceInternalName) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public void visitNestHost(String nestHost) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public void visitOuterClass(String ownerTypeInternalName, String methodName, String methodDescriptor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public void visitNestMember(String nestMember) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public void visitInnerClass(String internalName, String outerName, String innerName, int modifiers) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @MaybeNull
        public RecordComponentVisitor visitRecordComponent(String name, String descriptor, @MaybeNull String signature) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @MaybeNull
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @MaybeNull
        public AnnotationVisitor visitTypeAnnotation(int typeReference, @MaybeNull TypePath typePath, String descriptor, boolean visible) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @MaybeNull
        public FieldVisitor visitField(int modifiers, String name, String descriptor, @MaybeNull String signature, @MaybeNull Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @MaybeNull
        public MethodVisitor visitMethod(int modifiers, String internalName, String descriptor, @MaybeNull String signature, @MaybeNull String[] exceptionInternalName) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming declaring type for type member.")
        public void visitEnd() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected void resolve(Type type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected void resolve(Handle handle) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected void resolve(ConstantDynamic constant) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Observes an internal name of an object type that might be an array type.
         *
         * @param internalName The internal name to resolve.
         */
        private void observeInternalName(String internalName) {
            int index = internalName.lastIndexOf('[');
            if (index != -1) {
                internalName = internalName.substring(index + 2, internalName.length() - 1);
            }
            observedTypes.add(internalName);
        }

        protected void resolve(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * An annotation visitor that collects all type references.
         */
        protected class TypeReferenceAnnotationVisitor extends AnnotationVisitor {

            /**
             * Creates a new type reference-collecting annotation visitor.
             *
             * @param annotationVisitor The annotation visitor to delegate to.
             */
            protected TypeReferenceAnnotationVisitor(AnnotationVisitor annotationVisitor) {
                super(OpenedClassReader.ASM_API, annotationVisitor);
            }

            @Override
            public void visit(String name, Object value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitEnum(String name, String descriptor, String value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitAnnotation(String name, String descriptor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitArray(String name) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A field visitor that collects all type references.
         */
        protected class TypeReferenceFieldVisitor extends FieldVisitor {

            /**
             * Creates a new type reference-collecting field visitor.
             *
             * @param fieldVisitor The field visitor to delegate to.
             */
            protected TypeReferenceFieldVisitor(FieldVisitor fieldVisitor) {
                super(OpenedClassReader.ASM_API, fieldVisitor);
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A method visitor that collects all type references.
         */
        protected class TypeReferenceMethodVisitor extends MethodVisitor {

            /**
             * Creates a new type reference-collecting method visitor.
             *
             * @param methodVisitor The method visitor to delegate to.
             */
            protected TypeReferenceMethodVisitor(MethodVisitor methodVisitor) {
                super(OpenedClassReader.ASM_API, methodVisitor);
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitAnnotationDefault() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitTypeAnnotation(int typeReference, @MaybeNull TypePath typePath, String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitParameterAnnotation(int index, String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitInsnAnnotation(int typeReference, @MaybeNull TypePath typePath, String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitTryCatchAnnotation(int typeReference, @MaybeNull TypePath typePath, String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @MaybeNull
            public AnnotationVisitor visitLocalVariableAnnotation(int typeReference, @MaybeNull TypePath typePath, Label[] start, Label[] end, int[] offset, String descriptor, boolean visible) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitTypeInsn(int opcode, String internalName) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitFieldInsn(int opcode, String ownerInternalName, String name, String descriptor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitMethodInsn(int opcode, String ownerInternalName, String name, String descriptor, boolean isInterface) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitInvokeDynamicInsn(String name, String descriptor, Handle handle, Object... argument) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitLdcInsn(Object value) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitMultiANewArrayInsn(String descriptor, int dimension) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitTryCatchBlock(Label start, Label end, Label handler, @MaybeNull String typeInternalName) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }
}
