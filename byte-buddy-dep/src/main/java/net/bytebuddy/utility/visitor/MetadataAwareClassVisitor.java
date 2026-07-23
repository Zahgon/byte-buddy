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
package net.bytebuddy.utility.visitor;

import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.Attribute;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.ModuleVisitor;
import org.objectweb.asm.RecordComponentVisitor;
import org.objectweb.asm.TypePath;

/**
 * A class visitor that traces invocations of visitation methods and notifies if a nest host or outer class was not visited.
 */
public abstract class MetadataAwareClassVisitor extends ClassVisitor {

    /**
     * {@code true} if the sources were not yet visited.
     */
    private boolean triggerSource;

    /**
     * {@code true} if the module information was not yet visited.
     */
    private boolean triggerModule;

    /**
     * {@code true} if the nest host was not yet visited.
     */
    private boolean triggerNestHost;

    /**
     * {@code true} if the outer class was not yet visited.
     */
    private boolean triggerOuterClass;

    /**
     * {@code true} if the attribute visitation is not yet completed.
     */
    private boolean triggerAttributes;

    /**
     * Creates a metadata aware class visitor.
     *
     * @param api          The API version.
     * @param classVisitor The class visitor to delegate to.
     */
    protected MetadataAwareClassVisitor(int api, ClassVisitor classVisitor) {
        super(api, classVisitor);
        triggerSource = true;
        triggerModule = true;
        triggerNestHost = true;
        triggerOuterClass = true;
        triggerAttributes = true;
    }

    protected void onSource() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onModule() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onNestHost() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onOuterType() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onAfterAttributes() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Considers triggering a source visitation.
     */
    private void considerTriggerSource() {
        if (triggerSource) {
            triggerSource = false;
            onSource();
        }
    }

    /**
     * Considers triggering a module visitation.
     */
    private void considerTriggerModule() {
        if (triggerModule) {
            triggerModule = false;
            onModule();
        }
    }

    /**
     * Considers triggering a nest host visitation.
     */
    private void considerTriggerNestHost() {
        if (triggerNestHost) {
            triggerNestHost = false;
            onNestHost();
        }
    }

    /**
     * Considers triggering an outer class visitation.
     */
    private void considerTriggerOuterClass() {
        if (triggerOuterClass) {
            triggerOuterClass = false;
            onOuterType();
        }
    }

    /**
     * Considers triggering the after attribute visitation.
     */
    private void considerTriggerAfterAttributes() {
        if (triggerAttributes) {
            triggerAttributes = false;
            onAfterAttributes();
        }
    }

    @Override
    public final void visitSource(@MaybeNull String source, @MaybeNull String debug) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitSource(@MaybeNull String source, @MaybeNull String debug) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    @MaybeNull
    public final ModuleVisitor visitModule(String name, int access, @MaybeNull String version) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    protected ModuleVisitor onVisitModule(String name, int modifiers, @MaybeNull String version) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitNestHost(String nestHost) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitNestHost(String nestHost) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitOuterClass(String owner, @MaybeNull String name, @MaybeNull String descriptor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitOuterClass(String owner, @MaybeNull String name, @MaybeNull String descriptor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitPermittedSubclass(String permittedSubclass) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitPermittedSubclass(String permittedSubclass) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    @MaybeNull
    public final RecordComponentVisitor visitRecordComponent(String name, String descriptor, @MaybeNull String signature) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    protected RecordComponentVisitor onVisitRecordComponent(String name, String descriptor, @MaybeNull String signature) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    @MaybeNull
    public final AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    protected AnnotationVisitor onVisitAnnotation(String descriptor, boolean visible) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    @MaybeNull
    public final AnnotationVisitor visitTypeAnnotation(int typeReference, TypePath typePath, String descriptor, boolean visible) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    protected AnnotationVisitor onVisitTypeAnnotation(int typeReference, TypePath typePath, String descriptor, boolean visible) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitAttribute(Attribute attribute) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitAttribute(Attribute attribute) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitNestMember(String nestMember) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitNestMember(String nestMember) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitInnerClass(String name, @MaybeNull String outerName, @MaybeNull String innerName, int modifiers) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitInnerClass(String internalName, @MaybeNull String outerName, @MaybeNull String innerName, int modifiers) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    @MaybeNull
    public final FieldVisitor visitField(int modifiers, String internalName, String descriptor, @MaybeNull String signature, @MaybeNull Object value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    protected FieldVisitor onVisitField(int modifiers, String internalName, String descriptor, @MaybeNull String signature, @MaybeNull Object value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    @MaybeNull
    public final MethodVisitor visitMethod(int modifiers, String internalName, String descriptor, @MaybeNull String signature, @MaybeNull String[] exception) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @MaybeNull
    protected MethodVisitor onVisitMethod(int modifiers, String internalName, String descriptor, @MaybeNull String signature, @MaybeNull String[] exception) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitEnd() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitEnd() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
