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
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;

/**
 * A {@link MethodVisitor} that adds a callback after visiting the exception table of a method.
 */
public abstract class ExceptionTableSensitiveMethodVisitor extends MethodVisitor {

    /**
     * {@code true} if the exception table callback was already triggered.
     */
    private boolean trigger;

    /**
     * Creates an exception table sensitive method visitor.
     *
     * @param api           The ASM API version.
     * @param methodVisitor The delegating method visitor.
     */
    protected ExceptionTableSensitiveMethodVisitor(int api, MethodVisitor methodVisitor) {
        super(api, methodVisitor);
        trigger = true;
    }

    /**
     * Considers if the end of the exception table was reached.
     */
    private void considerEndOfExceptionTable() {
        if (trigger) {
            trigger = false;
            onAfterExceptionTable();
        }
    }

    /**
     * Invoked after the exception table was visited. Typically, the exception table is visited by ASM at the beginning
     * of a method. It is however possible that a user adds exception table entries at a later point. Normally, this is
     * however not meaningful use of ASM.
     */
    protected abstract void onAfterExceptionTable();

    @Override
    public final void visitFrame(int type, int localVariableLength, @MaybeNull Object[] localVariable, int stackSize, @MaybeNull Object[] stack) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitFrame(int type, int localVariableLength, @MaybeNull Object[] localVariable, int stackSize, @MaybeNull Object[] stack) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitLabel(Label label) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitLabel(Label label) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitIntInsn(int opcode, int operand) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitIntInsn(int opcode, int operand) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitVarInsn(int opcode, int offset) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitVarInsn(int opcode, int offset) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitTypeInsn(int opcode, String type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitTypeInsn(int opcode, String type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitFieldInsn(int opcode, String owner, String name, String descriptor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    @SuppressWarnings("deprecation")
    public final void visitMethodInsn(int opcode, String owner, String name, String descriptor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Visits a method instruction.
     *
     * @param opcode     The visited opcode.
     * @param owner      The method's owner.
     * @param name       The method's internal name.
     * @param descriptor The method's descriptor.
     * @deprecated Use {@link ExceptionTableSensitiveMethodVisitor#onVisitMethodInsn(int, String, String, String, boolean)} instead.
     */
    @Deprecated
    @SuppressWarnings("deprecation")
    protected void onVisitMethodInsn(int opcode, String owner, String name, String descriptor) {
        super.visitMethodInsn(opcode, owner, name, descriptor);
    }

    @Override
    public final void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitInvokeDynamicInsn(String name, String descriptor, Handle handle, Object... argument) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitInvokeDynamicInsn(String name, String descriptor, Handle handle, Object... argument) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitJumpInsn(int opcode, Label label) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitJumpInsn(int opcode, Label label) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitLdcInsn(Object constant) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitLdcInsn(Object constant) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitIincInsn(int offset, int increment) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitIincInsn(int offset, int increment) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitTableSwitchInsn(int minimum, int maximum, Label defaultTarget, Label... label) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitTableSwitchInsn(int minimum, int maximum, Label defaultTarget, Label... label) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitLookupSwitchInsn(Label dflt, int[] key, Label[] label) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitLookupSwitchInsn(Label defaultTarget, int[] key, Label[] label) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitMultiANewArrayInsn(String descriptor, int dimensions) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitMultiANewArrayInsn(String descriptor, int dimensions) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Override
    public final void visitInsn(int opcode) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected void onVisitInsn(int opcode) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
