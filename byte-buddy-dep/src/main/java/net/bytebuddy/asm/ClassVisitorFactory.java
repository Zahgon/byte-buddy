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

import net.bytebuddy.ByteBuddy;
import net.bytebuddy.build.AccessControllerPlugin;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.modifier.FieldManifestation;
import net.bytebuddy.description.modifier.Ownership;
import net.bytebuddy.description.modifier.Visibility;
import net.bytebuddy.description.type.TypeDefinition;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.loading.MultipleParentClassLoader;
import net.bytebuddy.dynamic.scaffold.TypeValidation;
import net.bytebuddy.dynamic.scaffold.subclass.ConstructorStrategy;
import net.bytebuddy.implementation.ExceptionMethod;
import net.bytebuddy.implementation.FieldAccessor;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.MethodCall;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.implementation.bytecode.Duplication;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.TypeCreation;
import net.bytebuddy.implementation.bytecode.assign.Assigner;
import net.bytebuddy.implementation.bytecode.member.FieldAccess;
import net.bytebuddy.implementation.bytecode.member.MethodInvocation;
import net.bytebuddy.implementation.bytecode.member.MethodReturn;
import net.bytebuddy.implementation.bytecode.member.MethodVariableAccess;
import net.bytebuddy.matcher.ElementMatchers;
import net.bytebuddy.utility.CompoundList;
import net.bytebuddy.utility.OpenedClassReader;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.Attribute;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.ModuleVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.RecordComponentVisitor;
import org.objectweb.asm.Type;
import org.objectweb.asm.TypePath;
import java.lang.reflect.Method;
import java.security.PrivilegedAction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static net.bytebuddy.matcher.ElementMatchers.is;
import static net.bytebuddy.matcher.ElementMatchers.isProtected;
import static net.bytebuddy.matcher.ElementMatchers.named;

/**
 * A factory for wrapping a {@link ClassVisitor} in Byte Buddy's package namespace to a
 * {@link ClassVisitor} in any other namespace. Note that this API does not allow for the
 * passing of {@link Attribute}s. which must be filtered or propagated past this translation.
 * If the supplied visitors do not declare a method that Byte Buddy's version of ASM is aware
 * of, an {@link UnsupportedOperationException} is thrown.
 *
 * @param <T> The type of the mapped class visitor.
 */
@HashCodeAndEqualsPlugin.Enhance
public abstract class ClassVisitorFactory<T> {

    /**
     * The name of the delegate field containing an equivalent visitor.
     */
    private static final String DELEGATE = "delegate";

    /**
     * The name of a map with labels that have been translated previously.
     */
    private static final String LABELS = "labels";

    /**
     * The name of the method that wraps a translated visitor, including a {@code null} check.
     */
    private static final String WRAP = "wrap";

    /**
     * The type of the represented class visitor wrapper.
     */
    private final Class<?> type;

    /**
     * Creates a new factory.
     *
     * @param type The type of the represented class visitor wrapper.
     */
    protected ClassVisitorFactory(Class<?> type) {
        this.type = type;
    }

    public Class<?> getType() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <S> ClassVisitorFactory<S> of(Class<S> classVisitor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <S> ClassVisitorFactory<S> of(Class<S> classVisitor, ByteBuddy byteBuddy) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * A proxy for {@code java.security.AccessController#doPrivileged} that is activated if available.
     *
     * @param action The action to execute from a privileged context.
     * @param <T>    The type of the action's resolved value.
     * @return The action's resolved value.
     */
    @AccessControllerPlugin.Enhance
    private static <T> T doPrivileged(PrivilegedAction<T> action) {
        return action.run();
    }

    /**
     * Creates a builder for a visitor type.
     *
     * @param byteBuddy      The Byte Buddy instance to use.
     * @param sourceVisitor  The visitor type to map from.
     * @param targetVisitor  The visitor type to map to.
     * @param sourceTypePath The {@link TypePath} source type.
     * @param targetTypePath The {@link TypePath} target type.
     * @param appendix       The implementation to append to the constructor.
     * @return The created builder.
     * @throws Exception If an exception occurs.
     */
    private static DynamicType.Builder<?> toVisitorBuilder(ByteBuddy byteBuddy, Class<?> sourceVisitor, Class<?> targetVisitor, @MaybeNull Class<?> sourceTypePath, @MaybeNull Class<?> targetTypePath, Implementation appendix) throws Exception {
        DynamicType.Builder<?> builder = byteBuddy.subclass(sourceVisitor, ConstructorStrategy.Default.NO_CONSTRUCTORS).defineField(DELEGATE, targetVisitor, Visibility.PRIVATE, FieldManifestation.FINAL).defineConstructor(Visibility.PUBLIC).withParameters(targetVisitor).intercept(MethodCall.invoke(sourceVisitor.getDeclaredConstructor(int.class)).with(OpenedClassReader.ASM_API).andThen(FieldAccessor.ofField(DELEGATE).setsArgumentAt(0)).andThen(appendix)).defineMethod(WRAP, sourceVisitor, Visibility.PUBLIC, Ownership.STATIC).withParameters(targetVisitor).intercept(new Implementation.Simple(new NullCheckedConstruction(targetVisitor)));
        if (sourceTypePath == null || targetTypePath == null) {
            return builder;
        } else {
            return builder.defineMethod(TypePathTranslator.NAME, targetTypePath, Visibility.PRIVATE, Ownership.STATIC).withParameters(sourceTypePath).intercept(new Implementation.Simple(new TypePathTranslator(sourceTypePath, targetTypePath)));
        }
    }

    /**
     * Creates a builder for a method visitor type.
     *
     * @param byteBuddy             The Byte Buddy instance to use.
     * @param sourceVisitor         The visitor type to map from.
     * @param targetVisitor         The visitor type to map to.
     * @param sourceTypePath        The {@link TypePath} source type.
     * @param targetTypePath        The {@link TypePath} target type.
     * @param sourceLabel           The {@link Label} source type.
     * @param targetLabel           The {@link Label} target type.
     * @param sourceType            The {@link Type} source type.
     * @param targetType            The {@link Type} target type.
     * @param sourceHandle          The {@link Handle} source type.
     * @param targetHandle          The {@link Handle} target type.
     * @param sourceConstantDynamic The {@link ConstantDynamic} source type.
     * @param targetConstantDynamic The {@link ConstantDynamic} target type.
     * @return The created builder.
     * @throws Exception If an exception occurs.
     */
    private static DynamicType.Builder<?> toMethodVisitorBuilder(ByteBuddy byteBuddy, Class<?> sourceVisitor, Class<?> targetVisitor, @MaybeNull Class<?> sourceTypePath, @MaybeNull Class<?> targetTypePath, @MaybeNull Class<?> sourceLabel, @MaybeNull Class<?> targetLabel, @MaybeNull Class<?> sourceType, @MaybeNull Class<?> targetType, @MaybeNull Class<?> sourceHandle, @MaybeNull Class<?> targetHandle, @MaybeNull Class<?> sourceConstantDynamic, @MaybeNull Class<?> targetConstantDynamic) throws Exception {
        DynamicType.Builder<?> builder = toVisitorBuilder(byteBuddy, sourceVisitor, targetVisitor, sourceTypePath, targetTypePath, FieldAccessor.ofField(LABELS).setsValue(new StackManipulation.Compound(TypeCreation.of(TypeDescription.ForLoadedType.of(HashMap.class)), Duplication.SINGLE, MethodInvocation.invoke(TypeDescription.ForLoadedType.of(HashMap.class).getDeclaredMethods().filter(ElementMatchers.<MethodDescription.InDefinedShape>isConstructor().and(ElementMatchers.<MethodDescription.InDefinedShape>takesArguments(0))).getOnly())), Map.class));
        if (sourceLabel != null && targetLabel != null) {
            builder = builder.defineField(LABELS, Map.class, Visibility.PRIVATE, FieldManifestation.FINAL).defineMethod(LabelTranslator.NAME, targetLabel, Visibility.PRIVATE).withParameters(sourceLabel).intercept(new Implementation.Simple(new LabelTranslator(targetLabel))).defineMethod(LabelArrayTranslator.NAME, TypeDescription.ArrayProjection.of(TypeDescription.ForLoadedType.ForLoadedType.of(targetLabel)), Visibility.PRIVATE).withParameters(TypeDescription.ArrayProjection.of(TypeDescription.ForLoadedType.ForLoadedType.of(sourceLabel))).intercept(new Implementation.Simple(new LabelArrayTranslator(sourceLabel, targetLabel))).defineMethod(FrameTranslator.NAME, Object[].class, Visibility.PRIVATE).withParameters(Object[].class).intercept(new Implementation.Simple(new FrameTranslator(sourceLabel, targetLabel)));
        }
        if (sourceHandle != null && targetHandle != null) {
            builder = builder.defineMethod(HandleTranslator.NAME, targetHandle, Visibility.PRIVATE, Ownership.STATIC).withParameters(sourceHandle).intercept(new Implementation.Simple(new HandleTranslator(sourceHandle, targetHandle)));
        }
        if (sourceConstantDynamic != null && targetConstantDynamic != null && sourceHandle != null && targetHandle != null) {
            builder = builder.defineMethod(ConstantDynamicTranslator.NAME, targetConstantDynamic, Visibility.PRIVATE, Ownership.STATIC).withParameters(sourceConstantDynamic).intercept(new Implementation.Simple(new ConstantDynamicTranslator(sourceConstantDynamic, targetConstantDynamic, sourceHandle, targetHandle)));
        }
        return builder.defineMethod(ConstantTranslator.NAME, Object.class, Visibility.PRIVATE, Ownership.STATIC).withParameters(Object.class).intercept(new Implementation.Simple(new ConstantTranslator(sourceHandle, targetHandle, sourceType, targetType, sourceConstantDynamic, targetConstantDynamic))).defineMethod(ConstantArrayTranslator.NAME, Object[].class, Visibility.PRIVATE, Ownership.STATIC).withParameters(Object[].class).intercept(new Implementation.Simple(new ConstantArrayTranslator()));
    }

    /**
     * Creates an argument loader for a method parameter that requires conversion.
     *
     * @param source  The source type.
     * @param target  The target type.
     * @param method  The name of the method.
     * @param offset  The parameter offset
     * @param virtual {@code true} if the invoked method is virtual.
     * @return An appropriate argument loader factory.
     */
    private static MethodCall.ArgumentLoader.Factory toConvertedParameter(TypeDescription source, Class<?> target, String method, int offset, boolean virtual) {
        return new MethodCall.ArgumentLoader.ForStackManipulation(new StackManipulation.Compound(virtual ? MethodVariableAccess.loadThis() : StackManipulation.Trivial.INSTANCE, MethodVariableAccess.REFERENCE.loadFrom(offset), MethodInvocation.invoke(source.getDeclaredMethods().filter(named(method)).getOnly())), target);
    }

    /**
     * Creates a wrapper type for an {@link Attribute} to pass attribues along a visitor chain.
     *
     * @param builder       The builder to use for the wrapper type.
     * @param source        The {@link Attribute} type in the original namespace.
     * @param target        The {@link Attribute} type in the targeted namespace.
     * @param sourceWrapper The wrapper type for the {@link Attribute} type in the original namespace.
     * @param targetWrapper The wrapper type for the {@link Attribute} type in the targeted namespace.
     * @return The created dynamic type.
     * @throws Exception If the dynamic type cannot be built.
     */
    private static DynamicType toAttributeWrapper(DynamicType.Builder<?> builder, Class<?> source, Class<?> target, TypeDescription sourceWrapper, TypeDescription targetWrapper) throws Exception {
        return builder.defineField(DELEGATE, target, Visibility.PUBLIC, FieldManifestation.FINAL).defineConstructor(Visibility.PUBLIC).withParameters(target).intercept(MethodCall.invoke(source.getDeclaredConstructor(String.class)).onSuper().with(new StackManipulation.Compound(MethodVariableAccess.REFERENCE.loadFrom(1), FieldAccess.forField(new FieldDescription.ForLoadedField(target.getField("type"))).read()), String.class).andThen(FieldAccessor.ofField(DELEGATE).setsArgumentAt(0))).defineMethod(AttributeTranslator.NAME, source, Visibility.PUBLIC, Ownership.STATIC).withParameters(target).intercept(new Implementation.Simple(new AttributeTranslator(source, target, sourceWrapper, targetWrapper))).method(isProtected()).intercept(ExceptionMethod.throwing(UnsupportedOperationException.class)).method(named("isUnknown")).intercept(MethodCall.invoke(target.getMethod("isUnknown")).onField(DELEGATE)).method(named("isCodeAttribute")).intercept(MethodCall.invoke(target.getMethod("isCodeAttribute")).onField(DELEGATE)).make();
    }

    /**
     * Wraps a {@link ClassVisitor} within an instance of the supplied class visitor type.
     *
     * @param classVisitor The class visitor to wrap.
     * @return A class visitor that wraps the supplied class visitor.
     */
    public abstract T wrap(ClassVisitor classVisitor);

    /**
     * Unwraps an instance of the supplied class visitor as a {@link ClassVisitor}.
     *
     * @param classVisitor The class visitor to unwrap.
     * @return A class visitor that unwraps the supplied class visitor.
     */
    public abstract ClassVisitor unwrap(T classVisitor);

    /**
     * An appender that performs a {@code null}-checked construction.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class NullCheckedConstruction implements ByteCodeAppender {

        /**
         * The constructed type.
         */
        private final Class<?> type;

        /**
         * Creates a byte code appender for creating a {@code null}-checked construction.
         *
         * @param type The constructed type.
         */
        protected NullCheckedConstruction(Class<?> type) {
            this.type = type;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to translate a {@link Label} from one namespace to another.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class LabelTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "label";

        /**
         * The label type that is targeted.
         */
        private final Class<?> target;

        /**
         * Creates a new label translator.
         *
         * @param target The label type that is targeted.
         */
        protected LabelTranslator(Class<?> target) {
            this.target = target;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to translate an array of {@link Label}s from one namespace to another.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class LabelArrayTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "labels";

        /**
         * The {@link Label} type in the original namespace.
         */
        private final Class<?> sourceLabel;

        /**
         * The {@link Label} type in the targeted namespace.
         */
        private final Class<?> targetLabel;

        /**
         * Creates a new label array translator.
         *
         * @param sourceLabel The {@link Label} type in the original namespace.
         * @param targetLabel The {@link Label} type in the targeted namespace.
         */
        protected LabelArrayTranslator(Class<?> sourceLabel, Class<?> targetLabel) {
            this.sourceLabel = sourceLabel;
            this.targetLabel = targetLabel;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to translate a {@link Handle} from one namespace to another.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class HandleTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "handle";

        /**
         * The {@link Handle} type in the original namespace.
         */
        private final Class<?> sourceHandle;

        /**
         * The {@link Handle} type in the targeted namespace.
         */
        private final Class<?> targetHandle;

        /**
         * Creates a new handle translator.
         *
         * @param sourceHandle The {@link Handle} type in the original namespace.
         * @param targetHandle The {@link Handle} type in the targeted namespace.
         */
        protected HandleTranslator(Class<?> sourceHandle, Class<?> targetHandle) {
            this.sourceHandle = sourceHandle;
            this.targetHandle = targetHandle;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to translate a {@link ConstantDynamic} from one namespace to another.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class ConstantDynamicTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "constantDyanmic";

        /**
         * The {@link ConstantDynamic} type in the original namespace.
         */
        private final Class<?> sourceConstantDynamic;

        /**
         * The {@link ConstantDynamic} type in the targeted namespace.
         */
        private final Class<?> targetConstantDynamic;

        /**
         * The {@link Handle} type in the original namespace.
         */
        private final Class<?> sourceHandle;

        /**
         * The {@link Handle} type in the targeted namespace.
         */
        private final Class<?> targetHandle;

        /**
         * Creates a new constant dynamic translator.
         *
         * @param sourceConstantDynamic The {@link ConstantDynamic} type in the original namespace.
         * @param targetConstantDynamic The {@link ConstantDynamic} type in the targeted namespace.
         * @param sourceHandle          The {@link Handle} type in the original namespace.
         * @param targetHandle          The {@link Handle} type in the targeted namespace.
         */
        protected ConstantDynamicTranslator(Class<?> sourceConstantDynamic, Class<?> targetConstantDynamic, Class<?> sourceHandle, Class<?> targetHandle) {
            this.sourceConstantDynamic = sourceConstantDynamic;
            this.targetConstantDynamic = targetConstantDynamic;
            this.sourceHandle = sourceHandle;
            this.targetHandle = targetHandle;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to translate a constant value from one namespace to another.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class ConstantTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "constant";

        /**
         * The {@link Handle} type in the original namespace.
         */
        @MaybeNull
        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
        private final Class<?> sourceHandle;

        /**
         * The {@link Handle} type in the targeted namespace.
         */
        @MaybeNull
        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
        private final Class<?> targetHandle;

        /**
         * The {@link Type} type in the original namespace.
         */
        @MaybeNull
        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
        private final Class<?> sourceType;

        /**
         * The {@link Type} type in the targeted namespace.
         */
        @MaybeNull
        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
        private final Class<?> targetType;

        /**
         * The {@link ConstantDynamic} type in the original namespace.
         */
        @MaybeNull
        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
        private final Class<?> sourceConstantDynamic;

        /**
         * The {@link ConstantDynamic} type in the targeted namespace.
         */
        @MaybeNull
        @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
        private final Class<?> targetConstantDynamic;

        /**
         * Creates a new constant translator.
         *
         * @param sourceHandle          The {@link Handle} type in the original namespace.
         * @param targetHandle          The {@link Handle} type in the targeted namespace.
         * @param sourceType            The {@link Type} type in the original namespace.
         * @param targetType            The {@link Type} type in the targeted namespace.
         * @param sourceConstantDynamic The {@link ConstantDynamic} type in the original namespace.
         * @param targetConstantDynamic The {@link ConstantDynamic} type in the targeted namespace.
         */
        protected ConstantTranslator(@MaybeNull Class<?> sourceHandle, @MaybeNull Class<?> targetHandle, @MaybeNull Class<?> sourceType, @MaybeNull Class<?> targetType, @MaybeNull Class<?> sourceConstantDynamic, @MaybeNull Class<?> targetConstantDynamic) {
            this.sourceHandle = sourceHandle;
            this.targetHandle = targetHandle;
            this.sourceType = sourceType;
            this.targetType = targetType;
            this.sourceConstantDynamic = sourceConstantDynamic;
            this.targetConstantDynamic = targetConstantDynamic;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to translate an array of constants from one namespace to another.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class ConstantArrayTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "constants";

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to translate a stack map frame array from one namespace to another.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class FrameTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "frames";

        /**
         * The {@link Label} type in the original namespace.
         */
        private final Class<?> sourceLabel;

        /**
         * The {@link Label} type in the targeted namespace.
         */
        private final Class<?> targetLabel;

        /**
         * Creates a new frame translator.
         *
         * @param sourceLabel The {@link Label} type in the original namespace.
         * @param targetLabel The {@link Label} type in the targeted namespace.
         */
        protected FrameTranslator(Class<?> sourceLabel, Class<?> targetLabel) {
            this.sourceLabel = sourceLabel;
            this.targetLabel = targetLabel;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to translate a {@link TypePath} type from one namespace to another.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class TypePathTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "typePath";

        /**
         * The {@link TypePath} type in the original namespace.
         */
        private final Class<?> sourceTypePath;

        /**
         * The {@link TypePath} type in the targeted namespace.
         */
        private final Class<?> targetTypePath;

        /**
         * Creates a new type path translator.
         *
         * @param sourceTypePath The {@link TypePath} type in the original namespace.
         * @param targetTypePath The {@link TypePath} type in the targeted namespace.
         */
        protected TypePathTranslator(Class<?> sourceTypePath, Class<?> targetTypePath) {
            this.sourceTypePath = sourceTypePath;
            this.targetTypePath = targetTypePath;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A method to wrap an {@link Attribute}.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class AttributeTranslator implements ByteCodeAppender {

        /**
         * The name of the method.
         */
        protected static final String NAME = "attribute";

        /**
         * The {@link Attribute} type in the original namespace.
         */
        private final Class<?> sourceAttribute;

        /**
         * The {@link Attribute} type in the targeted namespace.
         */
        private final Class<?> targetAttribute;

        /**
         * The wrapper type for the {@link Attribute} type in the original namespace.
         */
        private final TypeDescription sourceWrapper;

        /**
         * The wrapper type for the {@link Attribute} type in the targeted namespace.
         */
        private final TypeDescription targetWrapper;

        /**
         * Creates a new attribute translator.
         *
         * @param sourceAttribute The {@link Attribute} type in the original namespace.
         * @param targetAttribute The {@link Attribute} type in the targeted namespace.
         * @param sourceWrapper   The wrapper type for the {@link Attribute} type in the original namespace.
         * @param targetWrapper   The wrapper type for the {@link Attribute} type in the targeted namespace.
         */
        protected AttributeTranslator(Class<?> sourceAttribute, Class<?> targetAttribute, TypeDescription sourceWrapper, TypeDescription targetWrapper) {
            this.sourceAttribute = sourceAttribute;
            this.targetAttribute = targetAttribute;
            this.sourceWrapper = sourceWrapper;
            this.targetWrapper = targetWrapper;
        }

        public Size apply(MethodVisitor methodVisitor, Implementation.Context implementationContext, MethodDescription instrumentedMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A factory for creating a wrapper for a {@link ClassVisitor}.
     *
     * @param <S> The type of the class visitor to map to.
     */
    @HashCodeAndEqualsPlugin.Enhance
    protected static class CreateClassVisitorFactory<S> implements PrivilegedAction<ClassVisitorFactory<S>> {

        /**
         * The type of the translated {@link ClassVisitor}.
         */
        private final Class<S> classVisitor;

        /**
         * The Byte Buddy instance to use.
         */
        private final ByteBuddy byteBuddy;

        /**
         * Creates a new factory for a class visitor wrapper.
         *
         * @param classVisitor The type of the translated {@link ClassVisitor}.
         * @param byteBuddy    The Byte Buddy instance to use.
         */
        protected CreateClassVisitorFactory(Class<S> classVisitor, ByteBuddy byteBuddy) {
            this.classVisitor = classVisitor;
            this.byteBuddy = byteBuddy;
        }

        public ClassVisitorFactory<S> run() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
