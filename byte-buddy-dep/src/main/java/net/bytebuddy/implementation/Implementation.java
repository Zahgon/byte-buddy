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
package net.bytebuddy.implementation;

import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.CachedReturnPlugin;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.annotation.AnnotationList;
import net.bytebuddy.description.annotation.AnnotationValue;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.method.ParameterList;
import net.bytebuddy.description.modifier.Visibility;
import net.bytebuddy.description.type.TypeDefinition;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.dynamic.scaffold.MethodGraph;
import net.bytebuddy.dynamic.scaffold.TypeInitializer;
import net.bytebuddy.dynamic.scaffold.TypeWriter;
import net.bytebuddy.implementation.attribute.AnnotationValueFilter;
import net.bytebuddy.implementation.auxiliary.AuxiliaryType;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.member.FieldAccess;
import net.bytebuddy.implementation.bytecode.member.MethodInvocation;
import net.bytebuddy.implementation.bytecode.member.MethodReturn;
import net.bytebuddy.implementation.bytecode.member.MethodVariableAccess;
import net.bytebuddy.utility.CompoundList;
import net.bytebuddy.utility.JavaConstant;
import net.bytebuddy.utility.RandomString;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * An implementation is responsible for implementing methods of a dynamically created type as byte code. An
 * implementation is applied in two stages:
 * <ol>
 * <li>The implementation is able to prepare an instrumented type by adding fields and/or helper methods that are
 * required for the methods implemented by this implementation. Furthermore,
 * {@link LoadedTypeInitializer}s  and byte code for the type initializer can be registered for the instrumented
 * type.</li>
 * <li>Any implementation is required to supply a byte code appender that is responsible for providing the byte code
 * to the instrumented methods that were delegated to this implementation. This byte code appender is also
 * be responsible for providing implementations for the methods added in step <i>1</i>.</li>
 * </ol>
 * <p>&nbsp;</p>
 * An implementation should provide meaningful implementations of both {@link java.lang.Object#equals(Object)}
 * and {@link Object#hashCode()} if it wants to avoid to be used twice within the creation of a dynamic type. For two
 * equal implementations only one will be applied on the creation of a dynamic type.
 */
public interface Implementation extends InstrumentedType.Prepareable {

    /**
     * Creates a byte code appender that determines the implementation of the instrumented type's methods.
     *
     * @param implementationTarget The target of the current implementation.
     * @return A byte code appender for implementing methods delegated to this implementation. This byte code appender
     * is also responsible for handling methods that were added by this implementation on the call to
     * {@link Implementation#prepare(InstrumentedType)}.
     */
    ByteCodeAppender appender(Target implementationTarget);

    /**
     * Represents an implementation that can be chained together with another implementation.
     */
    interface Composable extends Implementation {

        /**
         * Appends the supplied implementation to this implementation.
         *
         * @param implementation The subsequent implementation.
         * @return An implementation that combines this implementation with the provided one.
         */
        Implementation andThen(Implementation implementation);

        /**
         * Appends the supplied composable implementation to this implementation.
         *
         * @param implementation The subsequent composable implementation.
         * @return A composable implementation that combines this implementation with the provided one.
         */
        Composable andThen(Composable implementation);
    }

    /**
     * Represents a type-specific method invocation on the current instrumented type which is not legal from outside
     * the type such as a super method or default method invocation. Legal instances of special method invocations must
     * be equal to one another if they represent the same invocation target.
     */
    interface SpecialMethodInvocation extends StackManipulation {

        /**
         * Returns the method that represents this special method invocation. This method can be different even for
         * equal special method invocations, dependent on the method that was used to request such an invocation by the
         * means of a {@link Implementation.Target}.
         *
         * @return The method description that describes this instances invocation target.
         */
        MethodDescription getMethodDescription();

        /**
         * Returns the target type the represented method is invoked on.
         *
         * @return The type the represented method is invoked on.
         */
        TypeDescription getTypeDescription();

        /**
         * Checks that this special method invocation is compatible with the supplied type representation.
         *
         * @param token The type token to check against.
         * @return This special method invocation or an illegal invocation if the method invocation is not applicable.
         */
        SpecialMethodInvocation withCheckedCompatibilityTo(MethodDescription.TypeToken token);

        /**
         * Returns a method handle representing this special method invocation.
         *
         * @return A method handle for this special method invocation.
         */
        JavaConstant.MethodHandle toMethodHandle();

        /**
         * A canonical implementation of an illegal {@link Implementation.SpecialMethodInvocation}.
         */
        enum Illegal implements SpecialMethodInvocation {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public boolean isValid() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription getMethodDescription() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription getTypeDescription() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public SpecialMethodInvocation withCheckedCompatibilityTo(MethodDescription.TypeToken token) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public JavaConstant.MethodHandle toMethodHandle() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An abstract base implementation of a valid special method invocation.
         */
        abstract class AbstractBase extends StackManipulation.AbstractBase implements SpecialMethodInvocation {

            @Override
            @CachedReturnPlugin.Enhance("hashCode")
            public int hashCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public boolean equals(@MaybeNull Object other) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A canonical implementation of a {@link SpecialMethodInvocation}.
         */
        class Simple extends SpecialMethodInvocation.AbstractBase {

            /**
             * The method description that is represented by this legal special method invocation.
             */
            private final MethodDescription methodDescription;

            /**
             * The type description that is represented by this legal special method invocation.
             */
            private final TypeDescription typeDescription;

            /**
             * A stack manipulation representing the method's invocation on the type description.
             */
            private final StackManipulation stackManipulation;

            /**
             * Creates a new legal special method invocation.
             *
             * @param methodDescription The method that represents the special method invocation.
             * @param typeDescription   The type on which the method should be invoked on by an {@code INVOKESPECIAL}
             *                          invocation.
             * @param stackManipulation The stack manipulation that represents this special method invocation.
             */
            protected Simple(MethodDescription methodDescription, TypeDescription typeDescription, StackManipulation stackManipulation) {
                this.methodDescription = methodDescription;
                this.typeDescription = typeDescription;
                this.stackManipulation = stackManipulation;
            }

            public static SpecialMethodInvocation of(MethodDescription methodDescription, TypeDescription typeDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription getMethodDescription() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription getTypeDescription() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public SpecialMethodInvocation withCheckedCompatibilityTo(MethodDescription.TypeToken token) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public JavaConstant.MethodHandle toMethodHandle() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * The target of an implementation. Implementation targets must be immutable and can be queried without altering
     * the implementation result. An implementation target provides information on the type that is to be created
     * where it is the implementation's responsibility to cache expensive computations, especially such computations
     * that require reflective look-up.
     */
    interface Target {

        /**
         * Returns a description of the instrumented type.
         *
         * @return A description of the instrumented type.
         */
        TypeDescription getInstrumentedType();

        /**
         * Identifies the origin type of an implementation. The origin type describes the type that is subject to
         * any form of enhancement. If a subclass of a given type is generated, the base type of this subclass
         * describes the origin type. If a given type is redefined or rebased, the origin type is described by the
         * instrumented type itself.
         *
         * @return The origin type of this implementation.
         */
        TypeDefinition getOriginType();

        /**
         * Creates a special method invocation for invoking the super method of the given method.
         *
         * @param token A token of the method that is to be invoked as a super method.
         * @return The corresponding special method invocation which might be illegal if the requested invocation is not legal.
         */
        SpecialMethodInvocation invokeSuper(MethodDescription.SignatureToken token);

        /**
         * Creates a special method invocation for invoking a default method with the given token. The default method call must
         * not be ambiguous or an illegal special method invocation is returned.
         *
         * @param token A token of the method that is to be invoked as a default method.
         * @return The corresponding default method invocation which might be illegal if the requested invocation is not legal or ambiguous.
         */
        SpecialMethodInvocation invokeDefault(MethodDescription.SignatureToken token);

        /**
         * Creates a special method invocation for invoking a default method.
         *
         * @param targetType The interface on which the default method is to be invoked.
         * @param token      A token that uniquely describes the method to invoke.
         * @return The corresponding special method invocation which might be illegal if the requested invocation is
         * not legal.
         */
        SpecialMethodInvocation invokeDefault(MethodDescription.SignatureToken token, TypeDescription targetType);

        /**
         * Invokes a dominant method, i.e. if the method token can be invoked as a super method invocation, this invocation is considered dominant.
         * Alternatively, a method invocation is attempted on an interface type as a default method invocation only if this invocation is not ambiguous
         * for several interfaces.
         *
         * @param token The method token representing the method to be invoked.
         * @return A special method invocation for a method representing the method token.
         */
        SpecialMethodInvocation invokeDominant(MethodDescription.SignatureToken token);

        /**
         * A factory for creating an {@link Implementation.Target}.
         */
        interface Factory {

            /**
             * Creates an implementation target.
             *
             * @param instrumentedType The instrumented type.
             * @param methodGraph      A method graph of the instrumented type.
             * @param classFileVersion The type's class file version.
             * @return An implementation target for the instrumented type.
             */
            Target make(TypeDescription instrumentedType, MethodGraph.Linked methodGraph, ClassFileVersion classFileVersion);
        }

        /**
         * An abstract base implementation for an {@link Implementation.Target}.
         */
        @HashCodeAndEqualsPlugin.Enhance
        abstract class AbstractBase implements Target {

            /**
             * The instrumented type.
             */
            protected final TypeDescription instrumentedType;

            /**
             * The instrumented type's method graph.
             */
            protected final MethodGraph.Linked methodGraph;

            /**
             * The default method invocation mode to apply.
             */
            protected final DefaultMethodInvocation defaultMethodInvocation;

            /**
             * Creates a new implementation target.
             *
             * @param instrumentedType        The instrumented type.
             * @param methodGraph             The instrumented type's method graph.
             * @param defaultMethodInvocation The default method invocation mode to apply.
             */
            protected AbstractBase(TypeDescription instrumentedType, MethodGraph.Linked methodGraph, DefaultMethodInvocation defaultMethodInvocation) {
                this.instrumentedType = instrumentedType;
                this.methodGraph = methodGraph;
                this.defaultMethodInvocation = defaultMethodInvocation;
            }

            public TypeDescription getInstrumentedType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public SpecialMethodInvocation invokeDefault(MethodDescription.SignatureToken token) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public SpecialMethodInvocation invokeDefault(MethodDescription.SignatureToken token, TypeDescription targetType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public SpecialMethodInvocation invokeDominant(MethodDescription.SignatureToken token) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Determines if default method invocations are possible.
             */
            protected enum DefaultMethodInvocation {

                /**
                 * Permits default method invocations, if an interface declaring a default method is possible.
                 */
                ENABLED {

                    @Override
                    protected SpecialMethodInvocation apply(MethodGraph.Node node, TypeDescription targetType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * Does not permit default method invocations.
                 */
                DISABLED {

                    @Override
                    protected SpecialMethodInvocation apply(MethodGraph.Node node, TypeDescription targetType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ;

                public static DefaultMethodInvocation of(ClassFileVersion classFileVersion) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Resolves a default method invocation for a given node.
                 *
                 * @param node       The node representing the default method call.
                 * @param targetType The target type defining the default method.
                 * @return A suitable special method invocation.
                 */
                protected abstract SpecialMethodInvocation apply(MethodGraph.Node node, TypeDescription targetType);
            }
        }
    }

    /**
     * The context for an implementation application. An implementation context represents a mutable data structure
     * where any registration is irrevocable. Calling methods on an implementation context should be considered equally
     * sensitive as calling a {@link org.objectweb.asm.MethodVisitor}. As such, an implementation context and a
     * {@link org.objectweb.asm.MethodVisitor} are complementary for creating an new Java type.
     */
    interface Context extends MethodAccessorFactory {

        /**
         * Registers an auxiliary type as required for the current implementation. Registering a type will cause the
         * creation of this type even if this type is not effectively used for the current implementation.
         *
         * @param auxiliaryType The auxiliary type that is required for the current implementation.
         * @return A description of the registered auxiliary type.
         */
        TypeDescription register(AuxiliaryType auxiliaryType);

        /**
         * Caches a single value by storing it in form of a {@code private}, {@code final} and {@code static} field.
         * By caching values, expensive instance creations can be avoided and object identity can be preserved.
         * The field is initiated in a generated class's static initializer.
         *
         * @param fieldValue A stack manipulation for creating the value that is to be cached in a {@code static} field.
         *                   After executing the stack manipulation, exactly one value must be put onto the operand
         *                   stack which is assignable to the given {@code fieldType}.
         * @param fieldType  The type of the field for storing the cached value. This field's type determines the value
         *                   that is put onto the operand stack by this method's returned stack manipulation.
         * @return A description of a field that was defined on the instrumented type which contains the given value.
         */
        FieldDescription.InDefinedShape cache(StackManipulation fieldValue, TypeDescription fieldType);

        /**
         * Returns the instrumented type of the current implementation. The instrumented type is exposed with the intend of allowing optimal
         * byte code generation and not for implementing checks or changing the behavior of a {@link StackManipulation}.
         *
         * @return The instrumented type of the current implementation.
         */
        TypeDescription getInstrumentedType();

        /**
         * Returns the class file version of the currently creatgetClassFileVersioned dynamic type.
         *
         * @return The class file version of the currently created dynamic type.
         */
        ClassFileVersion getClassFileVersion();

        /**
         * Returns {@code true} if the explicit generation of stack map frames is expected.
         *
         * @return {@code true} if the explicit generation of stack map frames is expected.
         */
        FrameGeneration getFrameGeneration();

        /**
         * Indicates the frame generation being applied.
         */
        enum FrameGeneration {

            /**
             * Indicates that frames should be generated.
             */
            GENERATE(true) {

                @Override
                public void generate(MethodVisitor methodVisitor, int type, int stackCount, @MaybeNull Object[] stack, int changedLocalVariableCount, @MaybeNull Object[] changedLocalVariable, int fullLocalVariableCount, @MaybeNull Object[] fullLocalVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * Indicates that frames should be generated and expanded.
             */
            EXPAND(true) {

                @Override
                public void generate(MethodVisitor methodVisitor, int type, int stackCount, @MaybeNull Object[] stack, int changedLocalVariableCount, @MaybeNull Object[] changedLocalVariable, int fullLocalVariableCount, @MaybeNull Object[] fullLocalVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * Indicates that no frames should be generated.
             */
            DISABLED(false) {

                @Override
                public void generate(MethodVisitor methodVisitor, int type, int stackCount, @MaybeNull Object[] stack, int changedLocalVariableCount, @MaybeNull Object[] changedLocalVariable, int fullLocalVariableCount, @MaybeNull Object[] fullLocalVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ;

            /**
             * An empty array to reuse for empty frames.
             */
            private static final Object[] EMPTY = new Object[0];

            /**
             * {@code true} if frames should be generated.
             */
            private final boolean active;

            /**
             * Creates a new frame generation type.
             *
             * @param active {@code true} if frames should be generated.
             */
            FrameGeneration(boolean active) {
                this.active = active;
            }

            public boolean isActive() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void same(MethodVisitor methodVisitor, List<? extends TypeDefinition> localVariables) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void same1(MethodVisitor methodVisitor, TypeDefinition stackValue, List<? extends TypeDefinition> localVariables) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void append(MethodVisitor methodVisitor, List<? extends TypeDefinition> appended, List<? extends TypeDefinition> localVariables) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void chop(MethodVisitor methodVisitor, int chopped, List<? extends TypeDefinition> localVariables) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void full(MethodVisitor methodVisitor, List<? extends TypeDefinition> stackValues, List<? extends TypeDefinition> localVariables) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Writes frames to a {@link MethodVisitor}, if applicable.
             *
             * @param methodVisitor             The method visitor to use
             * @param type                      The frame type.
             * @param stackCount                The number of values on the operand stack.
             * @param stack                     The values on the operand stack up to {@code stackCount}, or {@code null}, if none.
             * @param changedLocalVariableCount The number of local variables that were changed.
             * @param changedLocalVariable      The values added to the local variable array up to {@code changedLocalVariableCount}
             *                                  or {@code null}, if none or not applicable.
             * @param fullLocalVariableCount    The number of local variables.
             * @param fullLocalVariable         The total number of local variables up to {@code fullLocalVariableCount} or
             *                                  {@code null}, if none.
             */
            protected abstract void generate(MethodVisitor methodVisitor, int type, int stackCount, @MaybeNull Object[] stack, int changedLocalVariableCount, @MaybeNull Object[] changedLocalVariable, int fullLocalVariableCount, @MaybeNull Object[] fullLocalVariable);

            private static Object[] toStackMapFrames(List<? extends TypeDefinition> typeDefinitions) {
                Object[] value = typeDefinitions.isEmpty() ? EMPTY : new Object[typeDefinitions.size()];
                for (int index = 0; index < typeDefinitions.size(); index++) {
                    value[index] = toStackMapFrame(typeDefinitions.get(index));
                }
                return value;
            }

            private static Object toStackMapFrame(TypeDefinition typeDefinition) {
                if (typeDefinition.represents(boolean.class) || typeDefinition.represents(byte.class) || typeDefinition.represents(short.class) || typeDefinition.represents(char.class) || typeDefinition.represents(int.class)) {
                    return Opcodes.INTEGER;
                } else if (typeDefinition.represents(long.class)) {
                    return Opcodes.LONG;
                } else if (typeDefinition.represents(float.class)) {
                    return Opcodes.FLOAT;
                } else if (typeDefinition.represents(double.class)) {
                    return Opcodes.DOUBLE;
                } else {
                    return typeDefinition.asErasure().getInternalName();
                }
            }
        }

        /**
         * Represents an extractable view of an {@link Implementation.Context} which
         * allows the retrieval of any registered auxiliary type.
         */
        interface ExtractableView extends Context {

            /**
             * Returns {@code true} if this implementation context permits the registration of any implicit type initializers.
             *
             * @return {@code true} if this implementation context permits the registration of any implicit type initializers.
             */
            boolean isEnabled();

            /**
             * Returns any {@link net.bytebuddy.implementation.auxiliary.AuxiliaryType} that was registered
             * with this {@link Implementation.Context}.
             *
             * @return A list of all manifested registered auxiliary types.
             */
            List<DynamicType> getAuxiliaryTypes();

            /**
             * Writes any information that was registered with an {@link Implementation.Context}
             * to the provided class visitor. This contains any fields for value caching, any accessor method and it
             * writes the type initializer. The type initializer must therefore never be written manually.
             *
             * @param drain                        The drain to write the type initializer to.
             * @param classVisitor                 The class visitor to which the extractable view is to be written.
             * @param annotationValueFilterFactory The annotation value filter factory to apply when writing annotation.
             */
            void drain(TypeInitializer.Drain drain, ClassVisitor classVisitor, AnnotationValueFilter.Factory annotationValueFilterFactory);

            /**
             * An abstract base implementation of an extractable view of an implementation context.
             */
            @HashCodeAndEqualsPlugin.Enhance
            abstract class AbstractBase implements ExtractableView {

                /**
                 * The instrumented type.
                 */
                protected final TypeDescription instrumentedType;

                /**
                 * The class file version of the dynamic type.
                 */
                protected final ClassFileVersion classFileVersion;

                /**
                 * Determines the frame generation to be applied.
                 */
                protected final FrameGeneration frameGeneration;

                /**
                 * Create a new extractable view.
                 *
                 * @param instrumentedType The instrumented type.
                 * @param classFileVersion The class file version of the dynamic type.
                 * @param frameGeneration  Determines the frame generation to be applied.
                 */
                protected AbstractBase(TypeDescription instrumentedType, ClassFileVersion classFileVersion, FrameGeneration frameGeneration) {
                    this.instrumentedType = instrumentedType;
                    this.classFileVersion = classFileVersion;
                    this.frameGeneration = frameGeneration;
                }

                public TypeDescription getInstrumentedType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public ClassFileVersion getClassFileVersion() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public FrameGeneration getFrameGeneration() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A factory for creating a new implementation context.
         */
        interface Factory {

            /**
             * Creates a new implementation context.
             *
             * @param instrumentedType            The description of the type that is currently subject of creation.
             * @param auxiliaryTypeNamingStrategy The naming strategy for naming an auxiliary type.
             * @param typeInitializer             The type initializer of the created instrumented type.
             * @param classFileVersion            The class file version of the created class.
             * @param auxiliaryClassFileVersion   The class file version of any auxiliary classes.
             * @return An implementation context in its extractable view.
             * @deprecated Use {@link Implementation.Context.Factory#make(TypeDescription, AuxiliaryType.NamingStrategy, TypeInitializer, ClassFileVersion, ClassFileVersion, Implementation.Context.FrameGeneration)}.
             */
            @Deprecated
            ExtractableView make(TypeDescription instrumentedType, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion classFileVersion, ClassFileVersion auxiliaryClassFileVersion);

            /**
             * Creates a new implementation context.
             *
             * @param instrumentedType            The description of the type that is currently subject of creation.
             * @param auxiliaryTypeNamingStrategy The naming strategy for naming an auxiliary type.
             * @param typeInitializer             The type initializer of the created instrumented type.
             * @param classFileVersion            The class file version of the created class.
             * @param auxiliaryClassFileVersion   The class file version of any auxiliary classes.
             * @param frameGeneration             Indicates the frame generation being applied.
             * @return An implementation context in its extractable view.
             */
            ExtractableView make(TypeDescription instrumentedType, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion classFileVersion, ClassFileVersion auxiliaryClassFileVersion, FrameGeneration frameGeneration);
        }

        /**
         * An implementation context that does not allow for any injections into the static initializer block. This can be useful when
         * redefining a class when it is not allowed to add methods to a class what is an implicit requirement when copying the static
         * initializer block into another method.
         */
        class Disabled extends ExtractableView.AbstractBase {

            /**
             * Creates a new disabled implementation context.
             *
             * @param instrumentedType The instrumented type.
             * @param classFileVersion The class file version to create the class in.
             * @param frameGeneration  Determines the frame generation to be applied.
             */
            protected Disabled(TypeDescription instrumentedType, ClassFileVersion classFileVersion, FrameGeneration frameGeneration) {
                super(instrumentedType, classFileVersion, frameGeneration);
            }

            public boolean isEnabled() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public List<DynamicType> getAuxiliaryTypes() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void drain(TypeInitializer.Drain drain, ClassVisitor classVisitor, AnnotationValueFilter.Factory annotationValueFilterFactory) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription register(AuxiliaryType auxiliaryType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape registerAccessorFor(SpecialMethodInvocation specialMethodInvocation, AccessType accessType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape registerGetterFor(FieldDescription fieldDescription, AccessType accessType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape registerSetterFor(FieldDescription fieldDescription, AccessType accessType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldDescription.InDefinedShape cache(StackManipulation fieldValue, TypeDescription fieldType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A factory for creating a {@link net.bytebuddy.implementation.Implementation.Context.Disabled}.
             */
            public enum Factory implements Context.Factory {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                /**
                 * {@inheritDoc}
                 */
                @Deprecated
                public ExtractableView make(TypeDescription instrumentedType, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion classFileVersion, ClassFileVersion auxiliaryClassFileVersion) {
                    return make(instrumentedType, auxiliaryTypeNamingStrategy, typeInitializer, classFileVersion, auxiliaryClassFileVersion, classFileVersion.isAtLeast(ClassFileVersion.JAVA_V6) ? FrameGeneration.GENERATE : FrameGeneration.DISABLED);
                }

                public ExtractableView make(TypeDescription instrumentedType, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion classFileVersion, ClassFileVersion auxiliaryClassFileVersion, FrameGeneration frameGeneration) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A default implementation of an {@link Implementation.Context.ExtractableView}
         * which serves as its own {@link MethodAccessorFactory}.
         */
        class Default extends ExtractableView.AbstractBase {

            /**
             * The name suffix to be appended to an accessor method.
             */
            public static final String ACCESSOR_METHOD_SUFFIX = "accessor";

            /**
             * The name prefix to be prepended to a field storing a cached value.
             */
            public static final String FIELD_CACHE_PREFIX = "cachedValue";

            /**
             * The naming strategy for naming auxiliary types that are registered.
             */
            private final AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy;

            /**
             * The type initializer of the created instrumented type.
             */
            private final TypeInitializer typeInitializer;

            /**
             * The class file version to use for auxiliary classes.
             */
            private final ClassFileVersion auxiliaryClassFileVersion;

            /**
             * A mapping of special method invocations to their accessor methods that each invoke their mapped invocation.
             */
            private final Map<SpecialMethodInvocation, DelegationRecord> registeredAccessorMethods;

            /**
             * The registered getters.
             */
            private final Map<FieldDescription, DelegationRecord> registeredGetters;

            /**
             * The registered setters.
             */
            private final Map<FieldDescription, DelegationRecord> registeredSetters;

            /**
             * A map of registered auxiliary types to their dynamic type representation.
             */
            private final Map<AuxiliaryType, DynamicType> auxiliaryTypes;

            /**
             * A map of already registered field caches to their field representation.
             */
            private final Map<FieldCacheEntry, FieldDescription.InDefinedShape> registeredFieldCacheEntries;

            /**
             * A set of registered field cache entries.
             */
            private final Set<FieldDescription.InDefinedShape> registeredFieldCacheFields;

            /**
             * The suffix to append to the names of accessor methods.
             */
            private final String suffix;

            /**
             * If {@code false}, the type initializer for this instance was already drained what prohibits the registration of additional cached field values.
             */
            private boolean fieldCacheCanAppendEntries;

            /**
             * Creates a new default implementation context.
             *
             * @param instrumentedType            The description of the type that is currently subject of creation.
             * @param classFileVersion            The class file version of the created class.
             * @param auxiliaryTypeNamingStrategy The naming strategy for naming an auxiliary type.
             * @param typeInitializer             The type initializer of the created instrumented type.
             * @param auxiliaryClassFileVersion   The class file version to use for auxiliary classes.
             * @param frameGeneration             Determines the frame generation to be applied.
             * @param suffix                      The suffix to append to the names of accessor methods.
             */
            protected Default(TypeDescription instrumentedType, ClassFileVersion classFileVersion, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion auxiliaryClassFileVersion, FrameGeneration frameGeneration, String suffix) {
                super(instrumentedType, classFileVersion, frameGeneration);
                this.auxiliaryTypeNamingStrategy = auxiliaryTypeNamingStrategy;
                this.typeInitializer = typeInitializer;
                this.auxiliaryClassFileVersion = auxiliaryClassFileVersion;
                this.suffix = suffix;
                registeredAccessorMethods = new HashMap<SpecialMethodInvocation, DelegationRecord>();
                registeredGetters = new HashMap<FieldDescription, DelegationRecord>();
                registeredSetters = new HashMap<FieldDescription, DelegationRecord>();
                auxiliaryTypes = new HashMap<AuxiliaryType, DynamicType>();
                registeredFieldCacheEntries = new HashMap<FieldCacheEntry, FieldDescription.InDefinedShape>();
                registeredFieldCacheFields = new HashSet<FieldDescription.InDefinedShape>();
                fieldCacheCanAppendEntries = true;
            }

            public boolean isEnabled() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape registerAccessorFor(SpecialMethodInvocation specialMethodInvocation, AccessType accessType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape registerGetterFor(FieldDescription fieldDescription, AccessType accessType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodDescription.InDefinedShape registerSetterFor(FieldDescription fieldDescription, AccessType accessType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription register(AuxiliaryType auxiliaryType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public List<DynamicType> getAuxiliaryTypes() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldDescription.InDefinedShape cache(StackManipulation fieldValue, TypeDescription fieldType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public void drain(TypeInitializer.Drain drain, ClassVisitor classVisitor, AnnotationValueFilter.Factory annotationValueFilterFactory) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A description of a field that stores a cached value.
             */
            protected static class CacheValueField extends FieldDescription.InDefinedShape.AbstractBase {

                /**
                 * The instrumented type.
                 */
                private final TypeDescription instrumentedType;

                /**
                 * The type of the cache's field.
                 */
                private final TypeDescription.Generic fieldType;

                /**
                 * The name of the field.
                 */
                private final String name;

                /**
                 * Creates a new cache value field.
                 *
                 * @param instrumentedType The instrumented type.
                 * @param fieldType        The type of the cache's field.
                 * @param suffix           The suffix to use for the cache field's name.
                 * @param hashCode         The hash value of the field's value for creating a unique field name.
                 */
                protected CacheValueField(TypeDescription instrumentedType, TypeDescription.Generic fieldType, String suffix, int hashCode) {
                    this.instrumentedType = instrumentedType;
                    this.fieldType = fieldType;
                    name = FIELD_CACHE_PREFIX + "$" + suffix + "$" + RandomString.hashOf(hashCode);
                }

                public TypeDescription.Generic getType() {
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

                public String getName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A field cache entry for uniquely identifying a cached field. A cached field is described by the stack
             * manipulation that loads the field's value onto the operand stack and the type of the field.
             */
            protected static class FieldCacheEntry implements StackManipulation {

                /**
                 * The field value that is represented by this field cache entry.
                 */
                private final StackManipulation fieldValue;

                /**
                 * The field type that is represented by this field cache entry.
                 */
                private final TypeDescription fieldType;

                /**
                 * Creates a new field cache entry.
                 *
                 * @param fieldValue The field value that is represented by this field cache entry.
                 * @param fieldType  The field type that is represented by this field cache entry.
                 */
                protected FieldCacheEntry(StackManipulation fieldValue, TypeDescription fieldType) {
                    this.fieldValue = fieldValue;
                    this.fieldType = fieldType;
                }

                protected ByteCodeAppender storeIn(FieldDescription fieldDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                protected TypeDescription getFieldType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean isValid() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Size apply(MethodVisitor methodVisitor, Context implementationContext) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public int hashCode() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean equals(@MaybeNull Object other) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A base implementation of a method that accesses a property of an instrumented type.
             */
            protected abstract static class AbstractPropertyAccessorMethod extends MethodDescription.InDefinedShape.AbstractBase {

                public int getModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Returns the base modifiers, i.e. the modifiers that define the accessed property's features.
                 *
                 * @return Returns the base modifiers of the represented methods.
                 */
                protected abstract int getBaseModifiers();
            }

            /**
             * A description of an accessor method to access another method from outside the instrumented type.
             */
            protected static class AccessorMethod extends AbstractPropertyAccessorMethod {

                /**
                 * The instrumented type.
                 */
                private final TypeDescription instrumentedType;

                /**
                 * The method that is being accessed.
                 */
                private final MethodDescription methodDescription;

                /**
                 * The name of the method.
                 */
                private final String name;

                /**
                 * Creates a new accessor method.
                 *
                 * @param instrumentedType  The instrumented type.
                 * @param methodDescription The method that is being accessed.
                 * @param typeDescription   The targeted type of the accessor method.
                 * @param suffix            The suffix to append to the accessor method's name.
                 */
                protected AccessorMethod(TypeDescription instrumentedType, MethodDescription methodDescription, TypeDescription typeDescription, String suffix) {
                    this.instrumentedType = instrumentedType;
                    this.methodDescription = methodDescription;
                    name = methodDescription.getInternalName() + "$" + ACCESSOR_METHOD_SUFFIX + "$" + suffix + (typeDescription.isInterface() ? "$" + RandomString.hashOf(typeDescription.hashCode()) : "");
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

                @MaybeNull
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

                @Override
                protected int getBaseModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getInternalName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A description of a field getter method.
             */
            protected static class FieldGetter extends AbstractPropertyAccessorMethod {

                /**
                 * The instrumented type.
                 */
                private final TypeDescription instrumentedType;

                /**
                 * The field for which a getter is described.
                 */
                private final FieldDescription fieldDescription;

                /**
                 * The name of the getter method.
                 */
                private final String name;

                /**
                 * Creates a new field getter.
                 *
                 * @param instrumentedType The instrumented type.
                 * @param fieldDescription The field for which a getter is described.
                 * @param suffix           The name suffix for the field getter method.
                 */
                protected FieldGetter(TypeDescription instrumentedType, FieldDescription fieldDescription, String suffix) {
                    this.instrumentedType = instrumentedType;
                    this.fieldDescription = fieldDescription;
                    name = fieldDescription.getName() + "$" + ACCESSOR_METHOD_SUFFIX + "$" + suffix;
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

                @MaybeNull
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

                @Override
                protected int getBaseModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getInternalName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A description of a field setter method.
             */
            protected static class FieldSetter extends AbstractPropertyAccessorMethod {

                /**
                 * The instrumented type.
                 */
                private final TypeDescription instrumentedType;

                /**
                 * The field for which a setter is described.
                 */
                private final FieldDescription fieldDescription;

                /**
                 * The name of the field setter.
                 */
                private final String name;

                /**
                 * Creates a new field setter.
                 *
                 * @param instrumentedType The instrumented type.
                 * @param fieldDescription The field for which a setter is described.
                 * @param suffix           The name suffix for the field setter method.
                 */
                protected FieldSetter(TypeDescription instrumentedType, FieldDescription fieldDescription, String suffix) {
                    this.instrumentedType = instrumentedType;
                    this.fieldDescription = fieldDescription;
                    name = fieldDescription.getName() + "$" + ACCESSOR_METHOD_SUFFIX + "$" + suffix;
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

                @MaybeNull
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

                @Override
                protected int getBaseModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getInternalName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An abstract method pool entry that delegates the implementation of a method to itself.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected abstract static class DelegationRecord extends TypeWriter.MethodPool.Record.ForDefinedMethod implements ByteCodeAppender {

                /**
                 * The delegation method.
                 */
                protected final MethodDescription.InDefinedShape methodDescription;

                /**
                 * The record's visibility.
                 */
                protected final Visibility visibility;

                /**
                 * Creates a new delegation record.
                 *
                 * @param methodDescription The delegation method.
                 * @param visibility        The method's actual visibility.
                 */
                protected DelegationRecord(MethodDescription.InDefinedShape methodDescription, Visibility visibility) {
                    this.methodDescription = methodDescription;
                    this.visibility = visibility;
                }

                /**
                 * Returns this delegation record with the minimal visibility represented by the supplied access type.
                 *
                 * @param accessType The access type to enforce.
                 * @return A new version of this delegation record with the minimal implied visibility.
                 */
                protected abstract DelegationRecord with(AccessType accessType);

                public MethodDescription.InDefinedShape getMethod() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Sort getSort() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Visibility getVisibility() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void applyHead(MethodVisitor methodVisitor) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void applyBody(MethodVisitor methodVisitor, Context implementationContext, AnnotationValueFilter.Factory annotationValueFilterFactory) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public void applyAttributes(MethodVisitor methodVisitor, AnnotationValueFilter.Factory annotationValueFilterFactory) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Size applyCode(MethodVisitor methodVisitor, Context implementationContext) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeWriter.MethodPool.Record prepend(ByteCodeAppender byteCodeAppender) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An implementation of a {@link TypeWriter.MethodPool.Record} for implementing
             * an accessor method.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class AccessorMethodDelegation extends DelegationRecord {

                /**
                 * The stack manipulation that represents the requested special method invocation.
                 */
                private final StackManipulation accessorMethodInvocation;

                /**
                 * Creates a delegation to an accessor method.
                 *
                 * @param instrumentedType        The instrumented type.
                 * @param suffix                  The suffix to append to the method.
                 * @param accessType              The access type.
                 * @param specialMethodInvocation The actual method's invocation.
                 */
                protected AccessorMethodDelegation(TypeDescription instrumentedType, String suffix, AccessType accessType, SpecialMethodInvocation specialMethodInvocation) {
                    this(new AccessorMethod(instrumentedType, specialMethodInvocation.getMethodDescription(), specialMethodInvocation.getTypeDescription(), suffix), accessType.getVisibility(), specialMethodInvocation);
                }

                /**
                 * Creates a delegation to an accessor method.
                 *
                 * @param methodDescription        The accessor method.
                 * @param visibility               The method's visibility.
                 * @param accessorMethodInvocation The actual method's invocation.
                 */
                private AccessorMethodDelegation(MethodDescription.InDefinedShape methodDescription, Visibility visibility, StackManipulation accessorMethodInvocation) {
                    super(methodDescription, visibility);
                    this.accessorMethodInvocation = accessorMethodInvocation;
                }

                @Override
                protected DelegationRecord with(AccessType accessType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An implementation for a field getter.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class FieldGetterDelegation extends DelegationRecord {

                /**
                 * The field to read from.
                 */
                private final FieldDescription fieldDescription;

                /**
                 * Creates a new field getter implementation.
                 *
                 * @param instrumentedType The instrumented type.
                 * @param suffix           The suffix to use for the setter method.
                 * @param accessType       The method's access type.
                 * @param fieldDescription The field to write to.
                 */
                protected FieldGetterDelegation(TypeDescription instrumentedType, String suffix, AccessType accessType, FieldDescription fieldDescription) {
                    this(new FieldGetter(instrumentedType, fieldDescription, suffix), accessType.getVisibility(), fieldDescription);
                }

                /**
                 * Creates a new field getter implementation.
                 *
                 * @param methodDescription The delegation method.
                 * @param visibility        The delegation method's visibility.
                 * @param fieldDescription  The field to read.
                 */
                private FieldGetterDelegation(MethodDescription.InDefinedShape methodDescription, Visibility visibility, FieldDescription fieldDescription) {
                    super(methodDescription, visibility);
                    this.fieldDescription = fieldDescription;
                }

                @Override
                protected DelegationRecord with(AccessType accessType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * An implementation for a field setter.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class FieldSetterDelegation extends DelegationRecord {

                /**
                 * The field to write to.
                 */
                private final FieldDescription fieldDescription;

                /**
                 * Creates a new field setter implementation.
                 *
                 * @param instrumentedType The instrumented type.
                 * @param suffix           The suffix to use for the setter method.
                 * @param accessType       The method's access type.
                 * @param fieldDescription The field to write to.
                 */
                protected FieldSetterDelegation(TypeDescription instrumentedType, String suffix, AccessType accessType, FieldDescription fieldDescription) {
                    this(new FieldSetter(instrumentedType, fieldDescription, suffix), accessType.getVisibility(), fieldDescription);
                }

                /**
                 * Creates a new field setter.
                 *
                 * @param methodDescription The field accessor method.
                 * @param visibility        The delegation method's visibility.
                 * @param fieldDescription  The field to write to.
                 */
                private FieldSetterDelegation(MethodDescription.InDefinedShape methodDescription, Visibility visibility, FieldDescription fieldDescription) {
                    super(methodDescription, visibility);
                    this.fieldDescription = fieldDescription;
                }

                @Override
                protected DelegationRecord with(AccessType accessType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A factory for creating a {@link net.bytebuddy.implementation.Implementation.Context.Default}
             * that uses a random suffix for accessors.
             */
            public enum Factory implements ExtractableView.Factory {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                /**
                 * {@inheritDoc}
                 */
                @Deprecated
                public ExtractableView make(TypeDescription instrumentedType, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion classFileVersion, ClassFileVersion auxiliaryClassFileVersion) {
                    return make(instrumentedType, auxiliaryTypeNamingStrategy, typeInitializer, classFileVersion, auxiliaryClassFileVersion, classFileVersion.isAtLeast(ClassFileVersion.JAVA_V6) ? FrameGeneration.GENERATE : FrameGeneration.DISABLED);
                }

                public ExtractableView make(TypeDescription instrumentedType, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion classFileVersion, ClassFileVersion auxiliaryClassFileVersion, FrameGeneration frameGeneration) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A factory for creating a {@link net.bytebuddy.implementation.Implementation.Context.Default}
                 * that uses a given suffix for accessors.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class WithFixedSuffix implements ExtractableView.Factory {

                    /**
                     * The suffix to use.
                     */
                    private final String suffix;

                    /**
                     * Creates a factory for an implementation context with a fixed suffix.
                     *
                     * @param suffix The suffix to use.
                     */
                    public WithFixedSuffix(String suffix) {
                        this.suffix = suffix;
                    }

                    /**
                     * {@inheritDoc}
                     */
                    @Deprecated
                    public ExtractableView make(TypeDescription instrumentedType, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion classFileVersion, ClassFileVersion auxiliaryClassFileVersion) {
                        return make(instrumentedType, auxiliaryTypeNamingStrategy, typeInitializer, classFileVersion, auxiliaryClassFileVersion, classFileVersion.isAtLeast(ClassFileVersion.JAVA_V6) ? FrameGeneration.GENERATE : FrameGeneration.DISABLED);
                    }

                    public ExtractableView make(TypeDescription instrumentedType, AuxiliaryType.NamingStrategy auxiliaryTypeNamingStrategy, TypeInitializer typeInitializer, ClassFileVersion classFileVersion, ClassFileVersion auxiliaryClassFileVersion, FrameGeneration frameGeneration) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }
        }
    }

    /**
     * A compound implementation that allows to combine several implementations.
     * <p>&nbsp;</p>
     * Note that the combination of two implementation might break the contract for implementing
     * {@link java.lang.Object#equals(Object)} and {@link Object#hashCode()} as described for
     * {@link Implementation}.
     *
     * @see Implementation
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Compound implements Implementation {

        /**
         * All implementation that are represented by this compound implementation.
         */
        private final List<Implementation> implementations;

        /**
         * Creates a new immutable compound implementation.
         *
         * @param implementation The implementations to combine in their order.
         */
        public Compound(Implementation... implementation) {
            this(Arrays.asList(implementation));
        }

        /**
         * Creates a new immutable compound implementation.
         *
         * @param implementations The implementations to combine in their order.
         */
        public Compound(List<? extends Implementation> implementations) {
            this.implementations = new ArrayList<Implementation>();
            for (Implementation implementation : implementations) {
                if (implementation instanceof Compound.Composable) {
                    this.implementations.addAll(((Compound.Composable) implementation).implementations);
                    this.implementations.add(((Compound.Composable) implementation).composable);
                } else if (implementation instanceof Compound) {
                    this.implementations.addAll(((Compound) implementation).implementations);
                } else {
                    this.implementations.add(implementation);
                }
            }
        }

        public InstrumentedType prepare(InstrumentedType instrumentedType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ByteCodeAppender appender(Target implementationTarget) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A compound implementation that allows to combine several implementations and that is {@link Implementation.Composable}.
         * <p>&nbsp;</p>
         * Note that the combination of two implementation might break the contract for implementing
         * {@link java.lang.Object#equals(Object)} and {@link Object#hashCode()} as described for
         * {@link Implementation}.
         *
         * @see Implementation
         */
        @HashCodeAndEqualsPlugin.Enhance
        public static class Composable implements Implementation.Composable {

            /**
             * The composable implementation that is applied last.
             */
            private final Implementation.Composable composable;

            /**
             * All implementation that are represented by this compound implementation.
             */
            private final List<Implementation> implementations;

            /**
             * Creates a new compound composable.
             *
             * @param implementation An implementation that is represented by this compound implementation prior to the composable.
             * @param composable     The composable implementation that is applied last.
             */
            public Composable(Implementation implementation, Implementation.Composable composable) {
                this(Collections.singletonList(implementation), composable);
            }

            /**
             * Creates a new compound composable.
             *
             * @param implementations All implementation that are represented by this compound implementation excluding the composable.
             * @param composable      The composable implementation that is applied last.
             */
            public Composable(List<? extends Implementation> implementations, Implementation.Composable composable) {
                this.implementations = new ArrayList<Implementation>();
                for (Implementation implementation : implementations) {
                    if (implementation instanceof Compound.Composable) {
                        this.implementations.addAll(((Compound.Composable) implementation).implementations);
                        this.implementations.add(((Compound.Composable) implementation).composable);
                    } else if (implementation instanceof Compound) {
                        this.implementations.addAll(((Compound) implementation).implementations);
                    } else {
                        this.implementations.add(implementation);
                    }
                }
                if (composable instanceof Compound.Composable) {
                    this.implementations.addAll(((Compound.Composable) composable).implementations);
                    this.composable = ((Compound.Composable) composable).composable;
                } else {
                    this.composable = composable;
                }
            }

            public InstrumentedType prepare(InstrumentedType instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ByteCodeAppender appender(Target implementationTarget) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Implementation andThen(Implementation implementation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Implementation.Composable andThen(Implementation.Composable implementation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A simple implementation that does not register any members with the instrumented type.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class Simple implements Implementation {

        /**
         * Indicates that no additional local variable slots are required.
         */
        private static final int NO_ADDITIONAL_VARIABLES = 0;

        /**
         * The byte code appender to emmit.
         */
        private final ByteCodeAppender byteCodeAppender;

        /**
         * Creates a new simple implementation for the given byte code appenders.
         *
         * @param byteCodeAppender The byte code appenders to apply in their order of application.
         */
        public Simple(ByteCodeAppender... byteCodeAppender) {
            this.byteCodeAppender = new ByteCodeAppender.Compound(byteCodeAppender);
        }

        /**
         * Creates a new simple instrumentation for the given stack manipulations which are summarized in a
         * byte code appender that defines any requested method by these manipulations.
         *
         * @param stackManipulation The stack manipulation to apply in their order of application.
         */
        public Simple(StackManipulation... stackManipulation) {
            byteCodeAppender = new ByteCodeAppender.Simple(stackManipulation);
        }

        public static Implementation of(Dispatcher dispatcher) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Implementation of(Dispatcher dispatcher, int additionalVariableLength) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Implementation of(Dispatcher dispatcher, InstrumentedType.Prepareable prepareable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static Implementation of(Dispatcher dispatcher, InstrumentedType.Prepareable prepareable, int additionalVariableLength) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public InstrumentedType prepare(InstrumentedType instrumentedType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public ByteCodeAppender appender(Target implementationTarget) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A dispatcher for a simple {@link Implementation}, typically implemented as a lambda expression.
         */
        public interface Dispatcher {

            /**
             * Creates a stack manipulation from a simple method dispatch.
             *
             * @param implementationTarget The implementation target to use.
             * @param instrumentedMethod   The instrumented method.
             * @return The stack manipulation to apply.
             */
            StackManipulation apply(Target implementationTarget, MethodDescription instrumentedMethod);
        }

        /**
         * A {@link ByteCodeAppender} for a dispatcher.
         */
        @HashCodeAndEqualsPlugin.Enhance
        protected static class ForDispatcher implements Implementation {

            /**
             * The dispatcher to use.
             */
            private final Dispatcher dispatcher;

            /**
             * A preparation of the instrumented type.
             */
            private final InstrumentedType.Prepareable prepareable;

            /**
             * The additional length of the local variable array.
             */
            private final int additionalVariableLength;

            /**
             * Creates a new byte code appender for a dispatcher.
             *
             * @param dispatcher               The dispatcher to use.
             * @param prepareable              A preparation of the instrumented type.
             * @param additionalVariableLength The additional length of the local variable array.
             */
            protected ForDispatcher(Dispatcher dispatcher, InstrumentedType.Prepareable prepareable, int additionalVariableLength) {
                this.dispatcher = dispatcher;
                this.prepareable = prepareable;
                this.additionalVariableLength = additionalVariableLength;
            }

            public InstrumentedType prepare(InstrumentedType instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public ByteCodeAppender appender(Target implementationTarget) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An appender for a dispatcher-based simple implementation.
             */
            @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
            protected class Appender implements ByteCodeAppender {

                /**
                 * The implementation target.
                 */
                private final Target implementationTarget;

                /**
                 * Creates a new appender.
                 *
                 * @param implementationTarget The implementation target.
                 */
                protected Appender(Target implementationTarget) {
                    this.implementationTarget = implementationTarget;
                }

                public Size apply(MethodVisitor methodVisitor, Context implementationContext, MethodDescription instrumentedMethod) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }
}
