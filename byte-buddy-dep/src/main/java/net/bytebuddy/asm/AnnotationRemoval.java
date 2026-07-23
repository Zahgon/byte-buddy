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

import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.annotation.AnnotationDescription;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.field.FieldList;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.pool.TypePool;
import net.bytebuddy.utility.CompoundList;
import net.bytebuddy.utility.OpenedClassReader;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import java.util.HashMap;
import java.util.Map;
import static net.bytebuddy.matcher.ElementMatchers.any;
import static net.bytebuddy.matcher.ElementMatchers.isConstructor;
import static net.bytebuddy.matcher.ElementMatchers.isMethod;
import static net.bytebuddy.matcher.ElementMatchers.none;

/**
 * A visitor wrapper that removes annotations from the instrumented type.
 */
@HashCodeAndEqualsPlugin.Enhance
public class AnnotationRemoval extends AsmVisitorWrapper.AbstractBase {

    /**
     * Indicates that neither method annotations and method parameter annotations should be considered.
     */
    private static final int METHOD_NONE = -4;

    /**
     * Indicates that bother method annotations and method parameter annotations should be considered.
     */
    private static final int METHOD_ALL = -3;

    /**
     * Indicates that only method annotations should be considered.
     */
    private static final int METHOD_ONLY = -2;

    /**
     * Indicates that only method parameter annotations should be considered.
     */
    private static final int METHOD_PARAMETERS = -1;

    /**
     * {@code true} if annotations on the type should be removed.
     */
    private final boolean type;

    /**
     * Matches fields from which annotations should be removed.
     */
    private final ElementMatcher<? super FieldDescription.InDefinedShape> fieldMatcher;

    /**
     * Matches methods from which annotations should be removed.
     */
    private final ElementMatcher<? super MethodDescription> methodMatcher;

    /**
     * Matches annotations that should be removed.
     */
    private final ElementMatcher<? super AnnotationDescription> annotationMatcher;

    /**
     * Indices the method parameter index from which annotations should be removed,
     * or a negative value to indicate different treatment.
     */
    private final int parameters;

    /**
     * Creates a visitor for annotation removal.
     *
     * @param type              {@code true} if annotations on the type should be removed.
     * @param fieldMatcher      Matches fields from which annotations should be removed.
     * @param methodMatcher     Matches methods from which annotations should be removed.
     * @param annotationMatcher Matches annotations that should be removed.
     * @param parameters        Indices the method parameter index from which annotations should be removed,
     *                          or a negative value to indicate different treatment.
     */
    protected AnnotationRemoval(boolean type, ElementMatcher<? super FieldDescription.InDefinedShape.InDefinedShape> fieldMatcher, ElementMatcher<? super MethodDescription> methodMatcher, ElementMatcher<? super AnnotationDescription> annotationMatcher, int parameters) {
        this.type = type;
        this.fieldMatcher = fieldMatcher;
        this.methodMatcher = methodMatcher;
        this.annotationMatcher = annotationMatcher;
        this.parameters = parameters;
    }

    public static AnnotationRemoval strip(ElementMatcher<? super AnnotationDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onType() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onFields(ElementMatcher<? super FieldDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onMethods(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onMethodsAndParameters(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onMethodParameters(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onMethodParameter(ElementMatcher<? super MethodDescription> matcher, int parameter) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onConstructors(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onConstructorsAndParameters(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onConstructorParameters(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onConstructorParameter(ElementMatcher<? super MethodDescription> matcher, int parameter) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onInvokables(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onInvokablesAndParameters(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onInvokableParameters(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public AsmVisitorWrapper onInvokableParameter(ElementMatcher<? super MethodDescription> matcher, int parameter) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public ClassVisitor wrap(TypeDescription instrumentedType, ClassVisitor classVisitor, Implementation.Context implementationContext, TypePool typePool, FieldList<FieldDescription.InDefinedShape> fields, MethodList<?> methods, int writerFlags, int readerFlags) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * A class visitor that removes annotations.
     */
    private static class AnnotationRemovingClassVisitor extends ClassVisitor {

        /**
         * Matches fields from which annotations should be removed.
         */
        private final ElementMatcher<? super FieldDescription.InDefinedShape> fieldMatcher;

        /**
         * Matches methods from which annotations should be removed.
         */
        private final ElementMatcher<? super MethodDescription> methodMatcher;

        /**
         * Matches annotations that should be removed.
         */
        private final ElementMatcher<? super AnnotationDescription> annotationMatcher;

        /**
         * Indices the method parameter index from which annotations should be removed,
         * or a negative value to indicate different treatment.
         */
        private final int parameters;

        /**
         * A map of internal field names and descriptors to consider for removal.
         */
        private final Map<String, FieldDescription.InDefinedShape> fields;

        /**
         * A map of internal method names and descriptors to consider for removal.
         */
        private final Map<String, MethodDescription> methods;

        /**
         * A map of annotation type descriptors names and descriptors to consider for removal.
         */
        private final Map<String, AnnotationDescription> annotations;

        /**
         * Creates a class visitor for annotation removal.
         *
         * @param classVisitor      The class visitor to delegate to.
         * @param fieldMatcher      Matches fields from which annotations should be removed.
         * @param methodMatcher     Matches methods from which annotations should be removed.
         * @param annotationMatcher Matches annotations that should be removed.
         * @param parameters        Indices the method parameter index from which annotations should be removed,
         *                          or a negative value to indicate different treatment.
         * @param fields            A map of internal field names and descriptors to consider for removal.
         * @param methods           A map of internal method names and descriptors to consider for removal.
         * @param annotations       A map of annotation type descriptors names and descriptors to consider for removal.
         */
        private AnnotationRemovingClassVisitor(ClassVisitor classVisitor, ElementMatcher<? super FieldDescription.InDefinedShape> fieldMatcher, ElementMatcher<? super MethodDescription> methodMatcher, ElementMatcher<? super AnnotationDescription> annotationMatcher, int parameters, Map<String, FieldDescription.InDefinedShape> fields, Map<String, MethodDescription> methods, Map<String, AnnotationDescription> annotations) {
            super(OpenedClassReader.ASM_API, classVisitor);
            this.fieldMatcher = fieldMatcher;
            this.methodMatcher = methodMatcher;
            this.annotationMatcher = annotationMatcher;
            this.parameters = parameters;
            this.fields = fields;
            this.methods = methods;
            this.annotations = annotations;
        }

        @Override
        @MaybeNull
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @MaybeNull
        public FieldVisitor visitField(int modifiers, String internalName, String descriptor, String signature, Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @MaybeNull
        public MethodVisitor visitMethod(int modifiers, String internalName, String descriptor, String signature, String[] exception) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A field visitor that removes annotations.
     */
    private static class AnnotationRemovingFieldVisitor extends FieldVisitor {

        /**
         * Matches annotations that should be removed.
         */
        private final ElementMatcher<? super AnnotationDescription> annotationMatcher;

        /**
         * A map of annotation type descriptors names and descriptors to consider for removal.
         */
        private final Map<String, AnnotationDescription> annotations;

        /**
         * Creates a visitor for removing annotations from fields.
         *
         * @param fieldVisitor      The field visitor to delegate to.
         * @param annotationMatcher AMatches annotations that should be removed.
         * @param annotations       A map of annotation type descriptors names and descriptors to consider for removal.
         */
        private AnnotationRemovingFieldVisitor(FieldVisitor fieldVisitor, ElementMatcher<? super AnnotationDescription> annotationMatcher, Map<String, AnnotationDescription> annotations) {
            super(OpenedClassReader.ASM_API, fieldVisitor);
            this.annotationMatcher = annotationMatcher;
            this.annotations = annotations;
        }

        @Override
        @MaybeNull
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * Creates a visitor for removing annotations from methods and method parameters.
     */
    private static class AnnotationRemovingMethodVisitor extends MethodVisitor {

        /**
         * Matches annotations that should be removed.
         */
        private final ElementMatcher<? super AnnotationDescription> annotationMatcher;

        /**
         * A map of parameter indices to maps of annotation type descriptors names and descriptors to consider
         * for removal.
         */
        private final Map<Integer, Map<String, AnnotationDescription>> parameterAnnotations;

        /**
         * A map of annotation type descriptors names and descriptors to consider for removal.
         */
        private final Map<String, AnnotationDescription> annotations;

        /**
         * Creates an annotation removing method visitor.
         *
         * @param methodVisitor        The method visitor to delegate to.
         * @param annotationMatcher    Matches annotations that should be removed.
         * @param parameterAnnotations A map of parameter indices to maps of annotation type descriptors names and
         *                             descriptors to consider for removal.
         * @param annotations          A map of annotation type descriptors names and descriptors to consider for removal.
         */
        private AnnotationRemovingMethodVisitor(MethodVisitor methodVisitor, ElementMatcher<? super AnnotationDescription> annotationMatcher, Map<Integer, Map<String, AnnotationDescription>> parameterAnnotations, Map<String, AnnotationDescription> annotations) {
            super(OpenedClassReader.ASM_API, methodVisitor);
            this.annotationMatcher = annotationMatcher;
            this.parameterAnnotations = parameterAnnotations;
            this.annotations = annotations;
        }

        @Override
        @MaybeNull
        public AnnotationVisitor visitParameterAnnotation(int parameter, String descriptor, boolean visible) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @MaybeNull
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
