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
import net.bytebuddy.description.annotation.AnnotationList;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.attribute.AnnotationValueFilter;
import net.bytebuddy.implementation.attribute.FieldAttributeAppender;
import net.bytebuddy.implementation.attribute.MethodAttributeAppender;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.pool.TypePool;
import net.bytebuddy.utility.OpenedClassReader;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * A visitor that adds attributes to a class member.
 *
 * @param <T> The type of the attribute appender factory.
 */
@HashCodeAndEqualsPlugin.Enhance
public abstract class MemberAttributeExtension<T> {

    /**
     * The annotation value filter factory to apply.
     */
    protected final AnnotationValueFilter.Factory annotationValueFilterFactory;

    /**
     * The attribute appender factory to use.
     */
    protected final T attributeAppenderFactory;

    /**
     * Creates a new member attribute extension.
     *
     * @param annotationValueFilterFactory The annotation value filter factory to apply.
     * @param attributeAppenderFactory     The attribute appender factory to use.
     */
    protected MemberAttributeExtension(AnnotationValueFilter.Factory annotationValueFilterFactory, T attributeAppenderFactory) {
        this.annotationValueFilterFactory = annotationValueFilterFactory;
        this.attributeAppenderFactory = attributeAppenderFactory;
    }

    /**
     * A visitor that adds attributes to a field.
     */
    public static class ForField extends MemberAttributeExtension<FieldAttributeAppender.Factory> implements AsmVisitorWrapper.ForDeclaredFields.FieldVisitorWrapper {

        /**
         * Creates a field attribute extension that appends default values of annotations.
         */
        public ForField() {
            this(AnnotationValueFilter.Default.APPEND_DEFAULTS);
        }

        /**
         * Creates a field attribute extension.
         *
         * @param annotationValueFilterFactory The annotation value filter factory to apply.
         */
        public ForField(AnnotationValueFilter.Factory annotationValueFilterFactory) {
            this(annotationValueFilterFactory, FieldAttributeAppender.NoOp.INSTANCE);
        }

        /**
         * Creates a field attribute extension.
         *
         * @param annotationValueFilterFactory The annotation value filter factory to apply.
         * @param attributeAppenderFactory     The field attribute appender factory to use.
         */
        protected ForField(AnnotationValueFilter.Factory annotationValueFilterFactory, FieldAttributeAppender.Factory attributeAppenderFactory) {
            super(annotationValueFilterFactory, attributeAppenderFactory);
        }

        public ForField annotate(Annotation... annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForField annotate(List<? extends Annotation> annotations) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForField annotate(AnnotationDescription... annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForField annotate(Collection<? extends AnnotationDescription> annotations) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForField attribute(FieldAttributeAppender.Factory attributeAppenderFactory) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public FieldVisitor wrap(TypeDescription instrumentedType, FieldDescription.InDefinedShape fieldDescription, FieldVisitor fieldVisitor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AsmVisitorWrapper on(ElementMatcher<? super FieldDescription.InDefinedShape> matcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A field visitor to apply an field attribute appender.
         */
        private static class FieldAttributeVisitor extends FieldVisitor {

            /**
             * The field to add annotations to.
             */
            private final FieldDescription fieldDescription;

            /**
             * The field attribute appender to apply.
             */
            private final FieldAttributeAppender fieldAttributeAppender;

            /**
             * The annotation value filter to apply.
             */
            private final AnnotationValueFilter annotationValueFilter;

            /**
             * Creates a new field attribute visitor.
             *
             * @param fieldVisitor           The field visitor to apply changes to.
             * @param fieldDescription       The field to add annotations to.
             * @param fieldAttributeAppender The field attribute appender to apply.
             * @param annotationValueFilter  The annotation value filter to apply.
             */
            private FieldAttributeVisitor(FieldVisitor fieldVisitor, FieldDescription fieldDescription, FieldAttributeAppender fieldAttributeAppender, AnnotationValueFilter annotationValueFilter) {
                super(OpenedClassReader.ASM_API, fieldVisitor);
                this.fieldDescription = fieldDescription;
                this.fieldAttributeAppender = fieldAttributeAppender;
                this.annotationValueFilter = annotationValueFilter;
            }

            @Override
            public void visitEnd() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A visitor that adds attributes to a method.
     */
    public static class ForMethod extends MemberAttributeExtension<MethodAttributeAppender.Factory> implements AsmVisitorWrapper.ForDeclaredMethods.MethodVisitorWrapper {

        /**
         * Creates a method attribute extension.
         */
        public ForMethod() {
            this(AnnotationValueFilter.Default.APPEND_DEFAULTS);
        }

        /**
         * Creates a method attribute extension.
         *
         * @param annotationValueFilterFactory The annotation value filter factory to apply.
         */
        public ForMethod(AnnotationValueFilter.Factory annotationValueFilterFactory) {
            this(annotationValueFilterFactory, MethodAttributeAppender.NoOp.INSTANCE);
        }

        /**
         * Creates a method attribute extension.
         *
         * @param annotationValueFilterFactory The annotation value filter factory to apply.
         * @param attributeAppenderFactory     The method attribute appender factory to use.
         */
        protected ForMethod(AnnotationValueFilter.Factory annotationValueFilterFactory, MethodAttributeAppender.Factory attributeAppenderFactory) {
            super(annotationValueFilterFactory, attributeAppenderFactory);
        }

        public ForMethod annotateMethod(Annotation... annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForMethod annotateMethod(List<? extends Annotation> annotations) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForMethod annotateMethod(AnnotationDescription... annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForMethod annotateMethod(Collection<? extends AnnotationDescription> annotations) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForMethod annotateParameter(int index, Annotation... annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForMethod annotateParameter(int index, List<? extends Annotation> annotations) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForMethod annotateParameter(int index, AnnotationDescription... annotation) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForMethod annotateParameter(int index, Collection<? extends AnnotationDescription> annotations) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ForMethod attribute(MethodAttributeAppender.Factory attributeAppenderFactory) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodVisitor wrap(TypeDescription instrumentedType, MethodDescription instrumentedMethod, MethodVisitor methodVisitor, Implementation.Context implementationContext, TypePool typePool, int writerFlags, int readerFlags) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AsmVisitorWrapper on(ElementMatcher<? super MethodDescription> matcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A method visitor to apply a method attribute appender.
         */
        private static class AttributeAppendingMethodVisitor extends MethodVisitor {

            /**
             * The instrumented method.
             */
            private final MethodDescription methodDescription;

            /**
             * The field to add annotations to.
             */
            private final MethodAttributeAppender methodAttributeAppender;

            /**
             * The annotation value filter to apply.
             */
            private final AnnotationValueFilter annotationValueFilter;

            /**
             * {@code true} if the attribute appender was not yet applied.
             */
            private boolean applicable;

            /**
             * @param methodVisitor           The method visitor to apply changes to.
             * @param methodDescription       The method to add annotations to.
             * @param methodAttributeAppender The annotation value filter to apply.
             * @param annotationValueFilter   The annotation value filter to apply.
             */
            private AttributeAppendingMethodVisitor(MethodVisitor methodVisitor, MethodDescription methodDescription, MethodAttributeAppender methodAttributeAppender, AnnotationValueFilter annotationValueFilter) {
                super(OpenedClassReader.ASM_API, methodVisitor);
                this.methodDescription = methodDescription;
                this.methodAttributeAppender = methodAttributeAppender;
                this.annotationValueFilter = annotationValueFilter;
                applicable = true;
            }

            @Override
            public void visitCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public void visitEnd() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }
}
