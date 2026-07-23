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
package net.bytebuddy.dynamic.scaffold;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.description.annotation.AnnotationDescription;
import net.bytebuddy.description.annotation.AnnotationList;
import net.bytebuddy.description.annotation.AnnotationValue;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.field.FieldList;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.modifier.ModifierContributor;
import net.bytebuddy.description.module.ModuleDescription;
import net.bytebuddy.description.type.PackageDescription;
import net.bytebuddy.description.type.RecordComponentDescription;
import net.bytebuddy.description.type.RecordComponentList;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.description.type.TypeVariableToken;
import net.bytebuddy.dynamic.TargetType;
import net.bytebuddy.dynamic.Transformer;
import net.bytebuddy.implementation.LoadedTypeInitializer;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.utility.CompoundList;
import net.bytebuddy.utility.JavaType;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.Opcodes;
import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static net.bytebuddy.matcher.ElementMatchers.is;
import static net.bytebuddy.matcher.ElementMatchers.not;

/**
 * Implementations of this interface represent an instrumented type that is subject to change. Implementations
 * should however be immutable and return new instance when its builder methods are invoked.
 */
public interface InstrumentedType extends TypeDescription {

    /**
     * Creates a new instrumented type that defines the provided module metadata or no such metadata
     * if {@code null} is provided.
     *
     * @param moduleDescription The metadata to include or {@code null}.
     * @return A new instrumented type that is equal to this instrumented type but with adjusted module metadata.
     */
    InstrumentedType withModuleDescription(@MaybeNull ModuleDescription moduleDescription);

    /**
     * Creates a new instrumented type that includes a new field.
     *
     * @param token A token that represents the field's shape.
     * @return A new instrumented type that is equal to this instrumented type but with the additional field.
     */
    InstrumentedType withField(FieldDescription.Token token);

    /**
     * Creates a new instrumented type that includes a new field.
     *
     * @param token A token that represents the field's shape.
     * @param value The value that this assigned to this field.
     * @return A new instrumented type that is equal to this instrumented type but with the additional field.
     */
    InstrumentedType withAuxiliaryField(FieldDescription.Token token, Object value);

    /**
     * Creates a new instrumented type that includes a new method or constructor.
     *
     * @param token A token that represents the method's shape.
     * @return A new instrumented type that is equal to this instrumented type but with the additional method.
     */
    InstrumentedType withMethod(MethodDescription.Token token);

    /**
     * Creates a new instrumented type that includes a new record component.
     *
     * @param token A token that represents the record component's shape.
     * @return A new instrumented type that is equal to this instrumented type but with the additional record component.
     */
    InstrumentedType withRecordComponent(RecordComponentDescription.Token token);

    /**
     * Creates a new instrumented type with changed modifiers.
     *
     * @param modifiers The instrumented type's modifiers.
     * @return A new instrumented type that is equal to this instrumented type but with the given modifiers.
     */
    InstrumentedType withModifiers(int modifiers);

    /**
     * Creates a new instrumented type with the given interfaces implemented.
     *
     * @param interfaceTypes The interface types to implement.
     * @return A new instrumented type that is equal to this instrumented type but with the given interfaces implemented.
     */
    InstrumentedType withInterfaces(TypeList.Generic interfaceTypes);

    /**
     * Creates a new instrumented type with the given type variable defined.
     *
     * @param typeVariable The type variable to declare.
     * @return A new instrumented type that is equal to this instrumented type but with the given type variable declared.
     */
    InstrumentedType withTypeVariable(TypeVariableToken typeVariable);

    /**
     * Creates a new instrumented type with the given annotations.
     *
     * @param annotationDescriptions The annotations to add to the instrumented type.
     * @return A new instrumented type that is equal to this instrumented type but annotated with the given annotations
     */
    InstrumentedType withAnnotations(List<? extends AnnotationDescription> annotationDescriptions);

    /**
     * Creates a new instrumented type with the supplied nest host. An instrumented type can be its own nest host.
     * Setting a nest host removes all nest members from the instrumented type.
     *
     * @param nestHost The nest host of the created instrumented type.
     * @return A new instrumented type with the supplied type as its nest host.
     */
    InstrumentedType withNestHost(TypeDescription nestHost);

    /**
     * Creates a new instrumented types with the supplied nest members added to this instrumented type. The instrumented
     * type is defined as a nest host if this method is invoked. Any previous nest members are prepended to the supplied types.
     *
     * @param nestMembers The nest members to add to the created instrumented type.
     * @return A new instrumented type that applies the supplied nest members.
     */
    InstrumentedType withNestMembers(TypeList nestMembers);

    /**
     * Creates a new instrumented type with the supplied enclosing type.
     *
     * @param enclosingType The type to define as the created instrumented type's enclosing type.
     * @return A new instrumented type with the supplied type as its enclosing type.
     */
    InstrumentedType withEnclosingType(TypeDescription enclosingType);

    /**
     * Creates a new instrumented type with the supplied enclosing method.
     *
     * @param enclosingMethod The method to define as the created instrumented type's enclosing method.
     * @return A new instrumented type with the supplied method as its enclosing method.
     */
    InstrumentedType withEnclosingMethod(MethodDescription.InDefinedShape enclosingMethod);

    /**
     * Creates a new instrumented type that is declared by the supplied type.
     *
     * @param declaringType The type that declares the instrumented type or {@code null} if no such type exists.
     * @return A new instrumented type that is declared by the instrumented type.
     */
    InstrumentedType withDeclaringType(@MaybeNull TypeDescription declaringType);

    /**
     * Creates a new instrumented type that indicates that it declared the supplied types.
     *
     * @param declaredTypes The types to add to the created instrumented type as declared types.
     * @return A new instrumented type that indicates that it has declared the supplied types.
     */
    InstrumentedType withDeclaredTypes(TypeList declaredTypes);

    /**
     * Creates a new instrumented type that includes the supplied permitted subclasses or unseals the type.
     *
     * @param permittedSubclasses A list of permitted subclasses to include or {@code null} to unseal the type.
     * @return A new instrumented type that includes the supplied permitted subclasses or unseals the type.
     */
    InstrumentedType withPermittedSubclasses(@MaybeNull TypeList permittedSubclasses);

    /**
     * Creates a new instrumented type that indicates that is defined as a local class. Setting this property
     * resets the anonymous class property.
     *
     * @param localClass {@code true} if the instrumented type is supposed to be treated as a local class.
     * @return A new instrumented type that is treated as a local class.
     */
    InstrumentedType withLocalClass(boolean localClass);

    /**
     * Creates a new instrumented type that indicates that it is defined as an anonymous class. Setting this property
     * resets the local class property.
     *
     * @param anonymousClass {@code true} if the instrumented type is supposed to be treated as an anonymous class.
     * @return A new instrumented type that is treated as an anonymous class.
     */
    InstrumentedType withAnonymousClass(boolean anonymousClass);

    /**
     * Creates a new instrumented type that indicates that it defined as a record type. Setting this property to false
     * removes all record components.
     *
     * @param record {@code true} if the instrumented type is supposed to be a record.
     * @return A new instrumented type that is defined as a record.
     */
    InstrumentedType withRecord(boolean record);

    /**
     * Creates a new instrumented type that includes the given {@link net.bytebuddy.implementation.LoadedTypeInitializer}.
     *
     * @param loadedTypeInitializer The type initializer to include.
     * @return A new instrumented type that is equal to this instrumented type but with the additional type initializer.
     */
    InstrumentedType withInitializer(LoadedTypeInitializer loadedTypeInitializer);

    /**
     * Creates a new instrumented type that executes the given initializer in the instrumented type's
     * type initializer.
     *
     * @param byteCodeAppender The byte code to add to the type initializer.
     * @return A new instrumented type that is equal to this instrumented type but with the given stack manipulation
     * attached to its type initializer.
     */
    InstrumentedType withInitializer(ByteCodeAppender byteCodeAppender);

    /**
     * Returns the {@link net.bytebuddy.implementation.LoadedTypeInitializer}s that were registered
     * for this instrumented type.
     *
     * @return The registered loaded type initializers for this instrumented type.
     */
    LoadedTypeInitializer getLoadedTypeInitializer();

    /**
     * Returns this instrumented type's type initializer.
     *
     * @return This instrumented type's type initializer.
     */
    TypeInitializer getTypeInitializer();

    /**
     * Validates the instrumented type to define a legal Java type.
     *
     * @return This instrumented type as a non-modifiable type description.
     */
    TypeDescription validated();

    /**
     * Implementations represent an {@link InstrumentedType} with a flexible name.
     */
    interface WithFlexibleName extends InstrumentedType {

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withModuleDescription(@MaybeNull ModuleDescription moduleDescription);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withField(FieldDescription.Token token);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withAuxiliaryField(FieldDescription.Token token, Object value);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withMethod(MethodDescription.Token token);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withRecordComponent(RecordComponentDescription.Token token);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withModifiers(int modifiers);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withInterfaces(TypeList.Generic interfaceTypes);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withNestHost(TypeDescription nestHost);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withNestMembers(TypeList nestMembers);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withEnclosingType(@MaybeNull TypeDescription enclosingType);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withEnclosingMethod(MethodDescription.InDefinedShape enclosingMethod);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withDeclaringType(@MaybeNull TypeDescription declaringType);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withDeclaredTypes(TypeList declaredTypes);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withPermittedSubclasses(@MaybeNull TypeList permittedSubclasses);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withLocalClass(boolean localClass);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withAnonymousClass(boolean anonymousClass);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withRecord(boolean record);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withTypeVariable(TypeVariableToken typeVariable);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withAnnotations(List<? extends AnnotationDescription> annotationDescriptions);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withInitializer(LoadedTypeInitializer loadedTypeInitializer);

        /**
         * {@inheritDoc}
         */
        WithFlexibleName withInitializer(ByteCodeAppender byteCodeAppender);

        /**
         * Creates a new instrumented type with a changed name.
         *
         * @param name The name of the instrumented type.
         * @return A new instrumented type that has the given name.
         */
        WithFlexibleName withName(String name);

        /**
         * Applies a transformation onto all existing type variables of this instrumented type. A transformation is potentially unsafe
         * and it is the responsibility of the supplier to return a valid type variable token from the transformer.
         *
         * @param matcher     The matcher to decide what type variables to transform.
         * @param transformer The transformer to apply on all matched type variables.
         * @return A new instrumented type with all matched type variables transformed.
         */
        WithFlexibleName withTypeVariables(ElementMatcher<? super Generic> matcher, Transformer<TypeVariableToken> transformer);
    }

    /**
     * Implementations are able to prepare an {@link InstrumentedType}.
     */
    interface Prepareable {

        /**
         * Prepares a given instrumented type.
         *
         * @param instrumentedType The instrumented type in its current form.
         * @return The prepared instrumented type.
         */
        InstrumentedType prepare(InstrumentedType instrumentedType);

        /**
         * A prepareable that does not alter the instrumented type.
         */
        enum NoOp implements Prepareable {

            /**
             * The singleton instance.
             */
            INSTANCE;

            public InstrumentedType prepare(InstrumentedType instrumentedType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A factory for creating an {@link InstrumentedType}.
     */
    interface Factory {

        /**
         * Creates an instrumented type that represents the provided type.
         *
         * @param typeDescription The type to represent.
         * @return An appropriate instrumented type.
         */
        InstrumentedType.WithFlexibleName represent(TypeDescription typeDescription);

        /**
         * Creates a new instrumented type as a subclass.
         *
         * @param name       The type's name.
         * @param modifiers  The type's modifiers.
         * @param superClass The type's super class or {@code null} if no super class.
         * @return A new instrumented type representing a subclass of the given parameters.
         */
        InstrumentedType.WithFlexibleName subclass(String name, int modifiers, @MaybeNull TypeDescription.Generic superClass);

        /**
         * Default implementations of instrumented type factories.
         */
        enum Default implements Factory {

            /**
             * A factory for an instrumented type that allows to modify represented types.
             */
            MODIFIABLE {

                public InstrumentedType.WithFlexibleName represent(TypeDescription typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ,
            /**
             * A factory for an instrumented type that does not allow to modify represented types.
             */
            FROZEN {

                public InstrumentedType.WithFlexibleName represent(TypeDescription typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
            ;

            public InstrumentedType.WithFlexibleName subclass(String name, int modifiers, @MaybeNull TypeDescription.Generic superClass) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }

    /**
     * A default implementation of an instrumented type.
     */
    class Default extends AbstractBase.OfSimpleType implements InstrumentedType.WithFlexibleName {

        /**
         * A set containing all keywords of the Java programming language.
         */
        private static final Set<String> KEYWORDS = new HashSet<String>(Arrays.asList("abstract", "continue", "for", "new", "switch", "assert", "default", "goto", "package", "synchronized", "boolean", "do", "if", "private", "this", "break", "double", "implements", "protected", "throw", "byte", "else", "import", "public", "throws", "case", "enum", "instanceof", "return", "transient", "catch", "extends", "int", "short", "try", "char", "final", "interface", "static", "void", "class", "finally", "long", "strictfp", "volatile", "const", "float", "native", "super", "while"));

        /**
         * The binary name of the instrumented type.
         */
        private final String name;

        /**
         * The modifiers of the instrumented type.
         */
        private final int modifiers;

        /**
         * The generic super type of the instrumented type.
         */
        @MaybeNull
        private final Generic superClass;

        /**
         * The module metadata that this type implies or {@code null}.
         */
        @MaybeNull
        private final ModuleDescription moduleDescription;

        /**
         * The instrumented type's type variables in their tokenized form.
         */
        private final List<? extends TypeVariableToken> typeVariables;

        /**
         * A list of interfaces of the instrumented type.
         */
        private final List<? extends Generic> interfaceTypes;

        /**
         * A list of field tokens describing the fields of the instrumented type.
         */
        private final List<? extends FieldDescription.Token> fieldTokens;

        /**
         * A mapping of auxiliary field names to their mapped values.
         */
        private final Map<String, Object> auxiliaryFields;

        /**
         * A list of method tokens describing the methods of the instrumented type.
         */
        private final List<? extends MethodDescription.Token> methodTokens;

        /**
         * A list of record component tokens describing the record components of the instrumented type.
         */
        private final List<? extends RecordComponentDescription.Token> recordComponentTokens;

        /**
         * A list of annotations of the annotated type.
         */
        private final List<? extends AnnotationDescription> annotationDescriptions;

        /**
         * The type initializer of the instrumented type.
         */
        private final TypeInitializer typeInitializer;

        /**
         * The loaded type initializer of the instrumented type.
         */
        private final LoadedTypeInitializer loadedTypeInitializer;

        /**
         * The declaring type of the instrumented type or {@code null} if no such type exists.
         */
        @MaybeNull
        private final TypeDescription declaringType;

        /**
         * The enclosing method of the instrumented type or {@code null} if no such type exists.
         */
        @MaybeNull
        private final MethodDescription.InDefinedShape enclosingMethod;

        /**
         * The enclosing type of the instrumented type or {@code null} if no such type exists.
         */
        @MaybeNull
        private final TypeDescription enclosingType;

        /**
         * A list of types that are declared by this type.
         */
        private final List<? extends TypeDescription> declaredTypes;

        /**
         * A list of permitted subclasses or {@code null} if this type is not sealed.
         */
        @MaybeNull
        private final List<? extends TypeDescription> permittedSubclasses;

        /**
         * {@code true} if this type is an anonymous class.
         */
        private final boolean anonymousClass;

        /**
         * {@code true} if this type is a local class.
         */
        private final boolean localClass;

        /**
         * {@code true} if this class is a record class.
         */
        private final boolean record;

        /**
         * The nest host of this instrumented type or a description of {@link TargetType} if this type is its own nest host.
         */
        private final TypeDescription nestHost;

        /**
         * A list of all members of this types nest group excluding this type.
         */
        private final List<? extends TypeDescription> nestMembers;

        /**
         * Creates a new instrumented type.
         *
         * @param name                   The binary name of the instrumented type.
         * @param modifiers              The modifiers of the instrumented type.
         * @param moduleDescription      The module metadata that this type implies or {@code null}.
         * @param typeVariables          The instrumented type's type variables in their tokenized form.
         * @param superClass             The generic super type of the instrumented type.
         * @param interfaceTypes         A list of interfaces of the instrumented type.
         * @param fieldTokens            A list of field tokens describing the fields of the instrumented type.
         * @param auxiliaryFieldValues   A mapping of auxiliary field names to their mapped values.
         * @param methodTokens           A list of method tokens describing the methods of the instrumented type.
         * @param recordComponentTokens  A list of record component tokens describing the record components of the instrumented type.
         * @param annotationDescriptions A list of annotations of the annotated type.
         * @param typeInitializer        The type initializer of the instrumented type.
         * @param loadedTypeInitializer  The loaded type initializer of the instrumented type.
         * @param declaringType          The declaring type of the instrumented type or {@code null} if no such type exists.
         * @param enclosingMethod        The enclosing method of the instrumented type or {@code null} if no such type exists.
         * @param enclosingType          The enclosing type of the instrumented type or {@code null} if no such type exists.
         * @param declaredTypes          A list of types that are declared by this type.
         * @param permittedSubclasses    A list of permitted subclasses or {@code null} if this type is not sealed.
         * @param anonymousClass         {@code true} if this type is an anonymous class.
         * @param localClass             {@code true} if this type is a local class.
         * @param record                 {@code true} if this type is a record class.
         * @param nestHost               The nest host of this instrumented type or a description of {@link TargetType} if this type is its own nest host.
         * @param nestMembers            A list of all members of this types nest group excluding this type.
         */
        protected Default(String name, int modifiers, @MaybeNull ModuleDescription moduleDescription, List<? extends TypeVariableToken> typeVariables, @MaybeNull Generic superClass, List<? extends Generic> interfaceTypes, List<? extends FieldDescription.Token> fieldTokens, Map<String, Object> auxiliaryFieldValues, List<? extends MethodDescription.Token> methodTokens, List<? extends RecordComponentDescription.Token> recordComponentTokens, List<? extends AnnotationDescription> annotationDescriptions, TypeInitializer typeInitializer, LoadedTypeInitializer loadedTypeInitializer, @MaybeNull TypeDescription declaringType, @MaybeNull MethodDescription.InDefinedShape enclosingMethod, @MaybeNull TypeDescription enclosingType, List<? extends TypeDescription> declaredTypes, @MaybeNull List<? extends TypeDescription> permittedSubclasses, boolean anonymousClass, boolean localClass, boolean record, TypeDescription nestHost, List<? extends TypeDescription> nestMembers) {
            this.name = name;
            this.modifiers = modifiers;
            this.moduleDescription = moduleDescription;
            this.typeVariables = typeVariables;
            this.superClass = superClass;
            this.interfaceTypes = interfaceTypes;
            this.fieldTokens = fieldTokens;
            this.auxiliaryFields = auxiliaryFieldValues;
            this.methodTokens = methodTokens;
            this.recordComponentTokens = recordComponentTokens;
            this.annotationDescriptions = annotationDescriptions;
            this.typeInitializer = typeInitializer;
            this.loadedTypeInitializer = loadedTypeInitializer;
            this.declaringType = declaringType;
            this.enclosingMethod = enclosingMethod;
            this.enclosingType = enclosingType;
            this.declaredTypes = declaredTypes;
            this.permittedSubclasses = permittedSubclasses;
            this.anonymousClass = anonymousClass;
            this.localClass = localClass;
            this.record = record;
            this.nestHost = nestHost;
            this.nestMembers = nestMembers;
        }

        public static InstrumentedType of(String name, TypeDescription.Generic superClass, ModifierContributor.ForType... modifierContributor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static InstrumentedType of(String name, TypeDescription.Generic superClass, int modifiers) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withModifiers(int modifiers) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withField(FieldDescription.Token token) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withAuxiliaryField(FieldDescription.Token token, Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withMethod(MethodDescription.Token token) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withRecordComponent(RecordComponentDescription.Token token) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withInterfaces(TypeList.Generic interfaceTypes) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withAnnotations(List<? extends AnnotationDescription> annotationDescriptions) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withNestHost(TypeDescription nestHost) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withNestMembers(TypeList nestMembers) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withEnclosingType(@MaybeNull TypeDescription enclosingType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withEnclosingMethod(MethodDescription.InDefinedShape enclosingMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withDeclaringType(@MaybeNull TypeDescription declaringType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withDeclaredTypes(TypeList declaredTypes) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withPermittedSubclasses(@MaybeNull TypeList permittedSubclasses) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public WithFlexibleName withModuleDescription(@MaybeNull ModuleDescription moduleDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withTypeVariable(TypeVariableToken typeVariable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withName(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withTypeVariables(ElementMatcher<? super Generic> matcher, Transformer<TypeVariableToken> transformer) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withLocalClass(boolean localClass) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withAnonymousClass(boolean anonymousClass) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withRecord(boolean record) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withInitializer(LoadedTypeInitializer loadedTypeInitializer) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withInitializer(ByteCodeAppender byteCodeAppender) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public LoadedTypeInitializer getLoadedTypeInitializer() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeInitializer getTypeInitializer() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public MethodDescription.InDefinedShape getEnclosingMethod() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeDescription getEnclosingType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getDeclaredTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAnonymousType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isLocalType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public PackageDescription getPackage() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public ModuleDescription toModuleDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationList getDeclaredAnnotations() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeDescription getDeclaringType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public Generic getSuperClass() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getInterfaces() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public FieldList<FieldDescription.InDefinedShape> getDeclaredFields() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodList<MethodDescription.InDefinedShape> getDeclaredMethods() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getTypeVariables() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public int getModifiers() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getNestHost() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getNestMembers() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public RecordComponentList<RecordComponentDescription.InDefinedShape> getRecordComponents() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming super class for given instance.")
        public boolean isRecord() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isSealed() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getPermittedSubtypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription validated() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * Checks if an array of identifiers is a valid compound Java identifier.
         *
         * @param identifier an array of potentially invalid Java identifiers.
         * @return {@code true} if all identifiers are valid and the array is not empty.
         */
        private static boolean isValidIdentifier(String[] identifier) {
            if (identifier.length == 0) {
                return false;
            }
            for (String part : identifier) {
                if (!isValidIdentifier(part)) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Checks if a Java identifier is valid.
         *
         * @param identifier The identifier to check for validity.
         * @return {@code true} if the given identifier is valid.
         */
        private static boolean isValidIdentifier(String identifier) {
            if (KEYWORDS.contains(identifier) || identifier.length() == 0 || !(Character.isJavaIdentifierStart(identifier.charAt(0)) || Character.isUnicodeIdentifierStart(identifier.charAt(0)))) {
                return false;
            } else if (identifier.equals(PackageDescription.PACKAGE_CLASS_NAME) || identifier.equals(ModuleDescription.MODULE_CLASS_NAME)) {
                return true;
            }
            for (int index = 1; index < identifier.length(); index++) {
                if (!(Character.isJavaIdentifierPart(identifier.charAt(index)) || Character.isUnicodeIdentifierPart(identifier.charAt(index)))) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Checks if an identifier is a valid "Unqualified Name" for a field, a local variable or a formal parameter,
         * per JVMS 4.2.2.
         *
         * @param identifier The identifier to check for validity.
         * @return {@code true} if the given identifier is valid.
         */
        private static boolean isValidUnqualifiedNameIdentifier(String identifier) {
            if (identifier.length() == 0) {
                return false;
            }
            for (int index = 0; index < identifier.length(); index++) {
                switch(identifier.charAt(index)) {
                    case '.':
                    case ';':
                    case '[':
                    case '/':
                        return false;
                }
            }
            return true;
        }

        /**
         * Checks if an identifier is a valid "Unqualified Name" for a method, per JVMS 4.2.2.
         *
         * @param identifier The identifier to check for validity.
         * @return {@code true} if the given identifier is valid.
         */
        private static boolean isValidMethodIdentifier(String identifier) {
            if (identifier.length() == 0) {
                return false;
            }
            if (identifier.equals(MethodDescription.TYPE_INITIALIZER_INTERNAL_NAME) || identifier.equals(MethodDescription.CONSTRUCTOR_INTERNAL_NAME)) {
                return true;
            }
            for (int index = 0; index < identifier.length(); index++) {
                switch(identifier.charAt(index)) {
                    case '.':
                    case ';':
                    case '[':
                    case '/':
                    case '<':
                    case '>':
                        return false;
                }
            }
            return true;
        }
    }

    /**
     * A frozen representation of an instrumented type of which the structure must not be modified.
     */
    class Frozen extends AbstractBase.OfSimpleType implements InstrumentedType.WithFlexibleName {

        /**
         * The represented type description.
         */
        private final TypeDescription typeDescription;

        /**
         * The type's loaded type initializer.
         */
        private final LoadedTypeInitializer loadedTypeInitializer;

        /**
         * Creates a new frozen representation of an instrumented type.
         *
         * @param typeDescription       The represented type description.
         * @param loadedTypeInitializer The type's loaded type initializer.
         */
        protected Frozen(TypeDescription typeDescription, LoadedTypeInitializer loadedTypeInitializer) {
            this.typeDescription = typeDescription;
            this.loadedTypeInitializer = loadedTypeInitializer;
        }

        public AnnotationList getDeclaredAnnotations() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public int getModifiers() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getTypeVariables() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public Generic getSuperClass() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getInterfaces() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public FieldList<FieldDescription.InDefinedShape> getDeclaredFields() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodList<MethodDescription.InDefinedShape> getDeclaredMethods() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAnonymousType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isLocalType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public PackageDescription getPackage() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public ModuleDescription toModuleDescription() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeDescription getEnclosingType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeDescription getDeclaringType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getDeclaredTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public MethodDescription.InDefinedShape getEnclosingMethod() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public String getGenericSignature() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public int getActualModifiers(boolean superFlag) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getNestHost() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getNestMembers() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public RecordComponentList<RecordComponentDescription.InDefinedShape> getRecordComponents() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isRecord() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isSealed() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getPermittedSubtypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withModuleDescription(@MaybeNull ModuleDescription moduleDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withField(FieldDescription.Token token) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withAuxiliaryField(FieldDescription.Token token, Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withMethod(MethodDescription.Token token) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withRecordComponent(RecordComponentDescription.Token token) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withModifiers(int modifiers) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withInterfaces(TypeList.Generic interfaceTypes) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withTypeVariable(TypeVariableToken typeVariable) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withAnnotations(List<? extends AnnotationDescription> annotationDescriptions) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withNestHost(TypeDescription nestHost) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withNestMembers(TypeList nestMembers) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withEnclosingType(@MaybeNull TypeDescription enclosingType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withEnclosingMethod(MethodDescription.InDefinedShape enclosingMethod) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withDeclaringType(@MaybeNull TypeDescription declaringType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withDeclaredTypes(TypeList declaredTypes) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withPermittedSubclasses(@MaybeNull TypeList permittedSubclasses) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withLocalClass(boolean localClass) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withAnonymousClass(boolean anonymousClass) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withRecord(boolean record) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withInitializer(LoadedTypeInitializer loadedTypeInitializer) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withInitializer(ByteCodeAppender byteCodeAppender) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withName(String name) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public WithFlexibleName withTypeVariables(ElementMatcher<? super Generic> matcher, Transformer<TypeVariableToken> transformer) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public LoadedTypeInitializer getLoadedTypeInitializer() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeInitializer getTypeInitializer() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        @Override
        public ClassFileVersion getClassFileVersion() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription validated() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
