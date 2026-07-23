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
package net.bytebuddy.description.type;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.build.AccessControllerPlugin;
import net.bytebuddy.build.CachedReturnPlugin;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.ByteCodeElement;
import net.bytebuddy.description.ModifierReviewable;
import net.bytebuddy.description.TypeVariableSource;
import net.bytebuddy.description.annotation.AnnotationDescription;
import net.bytebuddy.description.annotation.AnnotationList;
import net.bytebuddy.description.annotation.AnnotationSource;
import net.bytebuddy.description.enumeration.EnumerationDescription;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.field.FieldList;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.module.ModuleDescription;
import net.bytebuddy.dynamic.TargetType;
import net.bytebuddy.implementation.bytecode.StackSize;
import net.bytebuddy.matcher.ElementMatcher;
import net.bytebuddy.utility.*;
import net.bytebuddy.utility.dispatcher.JavaDispatcher;
import net.bytebuddy.utility.nullability.AlwaysNull;
import net.bytebuddy.utility.nullability.MaybeNull;
import net.bytebuddy.utility.privilege.GetSystemPropertyAction;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.signature.SignatureVisitor;
import org.objectweb.asm.signature.SignatureWriter;
import java.io.Serializable;
import java.lang.annotation.Annotation;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.GenericDeclaration;
import java.lang.reflect.GenericSignatureFormatError;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.security.PrivilegedAction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static net.bytebuddy.matcher.ElementMatchers.is;

/**
 * Implementations of this interface represent a Java type, i.e. a class or interface. Instances of this interface always
 * represent non-generic types of sort {@link Generic.Sort#NON_GENERIC}.
 */
public interface TypeDescription extends TypeDefinition, ByteCodeElement, TypeVariableSource {

    /**
     * A representation of the {@link java.lang.Object} type.
     *
     * @deprecated Use {@link TypeDescription.ForLoadedType#of(Class)} instead.
     */
    @Deprecated
    TypeDescription OBJECT = LazyProxy.of(Object.class);

    /**
     * A representation of the {@link java.lang.String} type.
     *
     * @deprecated Use {@link TypeDescription.ForLoadedType#of(Class)} instead.
     */
    @Deprecated
    TypeDescription STRING = LazyProxy.of(String.class);

    /**
     * A representation of the {@link java.lang.Class} type.
     *
     * @deprecated Use {@link TypeDescription.ForLoadedType#of(Class)} instead.
     */
    @Deprecated
    TypeDescription CLASS = LazyProxy.of(Class.class);

    /**
     * A representation of the {@link java.lang.Throwable} type.
     *
     * @deprecated Use {@link TypeDescription.ForLoadedType#of(Class)} instead.
     */
    @Deprecated
    TypeDescription THROWABLE = LazyProxy.of(Throwable.class);

    /**
     * A representation of the {@code void} non-type.
     *
     * @deprecated Use {@link TypeDescription.ForLoadedType#of(Class)} instead.
     */
    @Deprecated
    TypeDescription VOID = LazyProxy.of(void.class);

    /**
     * A list of interfaces that are implicitly implemented by any array type.
     */
    TypeList.Generic ARRAY_INTERFACES = new TypeList.Generic.ForLoadedTypes(Cloneable.class, Serializable.class);

    /**
     * Represents any undefined property representing a type description that is instead represented as {@code null} in order
     * to resemble the Java reflection API which returns {@code null} and is intuitive to many Java developers.
     */
    @AlwaysNull
    TypeDescription UNDEFINED = null;

    /**
     * {@inheritDoc}
     */
    FieldList<FieldDescription.InDefinedShape> getDeclaredFields();

    /**
     * {@inheritDoc}
     */
    MethodList<MethodDescription.InDefinedShape> getDeclaredMethods();

    /**
     * {@inheritDoc}
     */
    RecordComponentList<RecordComponentDescription.InDefinedShape> getRecordComponents();

    /**
     * Checks if {@code value} is an instance of the type represented by this instance.
     *
     * @param value The object of interest.
     * @return {@code true} if the object is an instance of the type described by this instance.
     */
    boolean isInstance(Object value);

    /**
     * Checks if this type is assignable from the type described by this instance, for example for
     * {@code class Foo} and {@code class Bar extends Foo}, this method would return {@code true} for
     * {@code Foo.class.isAssignableFrom(Bar.class)}.
     *
     * @param type The type of interest.
     * @return {@code true} if this type is assignable from {@code type}.
     */
    boolean isAssignableFrom(Class<?> type);

    /**
     * Checks if this type is assignable from the type described by this instance, for example for
     * {@code class Foo} and {@code class Bar extends Foo}, this method would return {@code true} for
     * {@code Foo.class.isAssignableFrom(Bar.class)}.
     * <p>&nbsp;</p>
     * Implementations of this methods are allowed to delegate to
     * {@link TypeDescription#isAssignableFrom(Class)}
     *
     * @param typeDescription The type of interest.
     * @return {@code true} if this type is assignable from {@code type}.
     */
    boolean isAssignableFrom(TypeDescription typeDescription);

    /**
     * Checks if this type is assignable from the type described by this instance, for example for
     * {@code class Foo} and {@code class Bar extends Foo}, this method would return {@code true} for
     * {@code Bar.class.isAssignableTo(Foo.class)}.
     *
     * @param type The type of interest.
     * @return {@code true} if this type is assignable to {@code type}.
     */
    boolean isAssignableTo(Class<?> type);

    /**
     * Checks if this type is assignable from the type described by this instance, for example for
     * {@code class Foo} and {@code class Bar extends Foo}, this method would return {@code true} for
     * {@code Bar.class.isAssignableFrom(Foo.class)}.
     * <p>&nbsp;</p>
     * Implementations of this methods are allowed to delegate to
     * {@link TypeDescription#isAssignableTo(Class)}
     *
     * @param typeDescription The type of interest.
     * @return {@code true} if this type is assignable to {@code type}.
     */
    boolean isAssignableTo(TypeDescription typeDescription);

    /**
     * Returns {@code true} if this type and the supplied type are in a type hierarchy with each other, i.e. if this type is assignable
     * to the supplied type or the other way around.
     *
     * @param type The type of interest.
     * @return {@code true} if this type and the supplied type are in a type hierarchy with each other.
     */
    boolean isInHierarchyWith(Class<?> type);

    /**
     * Returns {@code true} if this type and the supplied type are in a type hierarchy with each other, i.e. if this type is assignable
     * to the supplied type or the other way around.
     *
     * @param typeDescription The type of interest.
     * @return {@code true} if this type and the supplied type are in a type hierarchy with each other.
     */
    boolean isInHierarchyWith(TypeDescription typeDescription);

    /**
     * {@inheritDoc}
     */
    @MaybeNull
    TypeDescription getComponentType();

    /**
     * {@inheritDoc}
     */
    @MaybeNull
    TypeDescription getDeclaringType();

    /**
     * Returns a list of types that are declared by this type. This list does not normally include anonymous types but might
     * include additional types if they are explicitly added to an instrumented type.
     *
     * @return A list of types that are declared within this type.
     */
    TypeList getDeclaredTypes();

    /**
     * Returns a description of the method that encloses this type. If this method is not enclosed by any type or is
     * enclosed by the type initializer, {@code null} is returned by this method.
     *
     * @return A description of the enclosing method of this type or {@code null} if there is no such method.
     */
    @MaybeNull
    MethodDescription.InDefinedShape getEnclosingMethod();

    /**
     * Returns a description of this type's enclosing type if any.
     *
     * @return A description of the enclosing type of this type or {@code null} if there is no such type.
     */
    @MaybeNull
    TypeDescription getEnclosingType();

    /**
     * Returns the type's actual modifiers as present in the class file. For example, a type cannot be {@code private}.
     * but it modifiers might reflect this property nevertheless if a class was defined as a private inner class. The
     * returned modifiers take also into account if the type is marked as {@link Deprecated}. Anonymous classes that are
     * enclosed in a static method or the type initializer are additionally marked as {@code final} as it is also done
     * by the Java compiler.
     *
     * @param superFlag {@code true} if the modifier's super flag should be set.
     * @return The type's actual modifiers.
     */
    int getActualModifiers(boolean superFlag);

    /**
     * Returns the simple name of this type.
     *
     * @return The simple name of this type.
     */
    String getSimpleName();

    /**
     * Returns a form of a type's simple name which only shortens the package name but not the names of outer classes.
     *
     * @return The long form of the simple name of this type.
     */
    String getLongSimpleName();

    /**
     * Returns the canonical name of this type if it exists.
     *
     * @return The canonical name of this type. Might be {@code null}.
     */
    @MaybeNull
    String getCanonicalName();

    /**
     * Checks if this type description represents an anonymous type.
     *
     * @return {@code true} if this type description represents an anonymous type.
     */
    boolean isAnonymousType();

    /**
     * Checks if this type description represents a local type.
     *
     * @return {@code true} if this type description represents a local type.
     */
    boolean isLocalType();

    /**
     * Checks if this type description represents a member type.
     *
     * @return {@code true} if this type description represents a member type.
     */
    boolean isMemberType();

    /**
     * Returns the package of the type described by this instance or {@code null} if the described type
     * is a primitive type or an array.
     *
     * @return The package of the type described by this instance or {@code null} if the described type
     * is a primitive type or an array.
     */
    @MaybeNull
    PackageDescription getPackage();

    /**
     * Returns a representation of a Java module that is represented by this type description, normally a
     * {@code module-info.class} file. If there is no module meta-data attached to the current class, {@code null}
     * is returned.
     *
     * @return A description of the module information of this type or {@code null} if no such information is available.
     */
    @MaybeNull
    ModuleDescription toModuleDescription();

    /**
     * Returns {@code true} if the represented type includes a module description.
     *
     * @return {@code true} if the represented type includes a module description.
     */
    boolean isModuleType();

    /**
     * Returns the annotations that this type declares or inherits from super types.
     *
     * @return A list of all inherited annotations.
     */
    AnnotationList getInheritedAnnotations();

    /**
     * Checks if two types are defined in the same package.
     *
     * @param typeDescription The type of interest.
     * @return {@code true} if this type and the given type are in the same package.
     */
    boolean isSamePackage(TypeDescription typeDescription);

    /**
     * Checks if this type represents a wrapper type for a primitive type. The {@link java.lang.Void} type is
     * not considered to be a wrapper type.
     *
     * @return {@code true} if this type represents a wrapper type.
     */
    boolean isPrimitiveWrapper();

    /**
     * Checks if instances of this type can be returned from an annotation method.
     *
     * @return {@code true} if instances of this type can be returned from an annotation method.
     */
    boolean isAnnotationReturnType();

    /**
     * Checks if instances of this type can be used for describing an annotation value.
     *
     * @return {@code true} if instances of this type can be used for describing an annotation value.
     */
    boolean isAnnotationValue();

    /**
     * Checks if instances of this type can be used for describing the given annotation value.
     *
     * @param value The value that is supposed to describe the annotation value for this instance.
     * @return {@code true} if instances of this type can be used for describing the given annotation value..
     */
    boolean isAnnotationValue(Object value);

    /**
     * Checks if this type represents a class that is a place holder for a package description.
     *
     * @return {@code true} if this type represents a package description.
     */
    boolean isPackageType();

    /**
     * Returns the amount of outer classes this type defines. If this type is not an inner type of another class, {@code 0} is returned.
     *
     * @return The number of outer classes relatively to this type.
     */
    int getInnerClassCount();

    /**
     * Indicates if this class is an inner class.
     *
     * @return {@code true} if this class is an inner class.
     */
    boolean isInnerClass();

    /**
     * Indicates if this class is a nested class.
     *
     * @return {@code true} if this class is a nested class.
     */
    boolean isNestedClass();

    /**
     * Returns a description of this type that represents this type as a boxed type for primitive types, unless its {@code void}.
     *
     * @return A description of this type in its boxed form.
     */
    TypeDescription asBoxed();

    /**
     * Returns a description of this type that represents this type as an unboxed type for boxing types, unless its {@link Void}.
     *
     * @return A description of this type in its unboxed form.
     */
    TypeDescription asUnboxed();

    /**
     * Returns the default value for this type, i.e. the zero value for a primitive type and {@code null} for a reference type.
     * For {@code void}, {@code null} is returned.
     *
     * @return This types default value.
     */
    @MaybeNull
    Object getDefaultValue();

    /**
     * Returns the nest host of this type. For types prior to Java 11, this type is returned which is the default nest host.
     *
     * @return The nest host of this type.
     */
    TypeDescription getNestHost();

    /**
     * Returns a list of members that are part of a nesting group. Prior to Java 11, a list that only contains this type is returned which is
     * the default nest group.
     *
     * @return A list of members of this nest group.
     */
    TypeList getNestMembers();

    /**
     * Checks if this class is the host of a nest group.
     *
     * @return {@code true} if this class is a nest group's host.
     */
    boolean isNestHost();

    /**
     * Checks if this type and the supplied type are members of the same nest group.
     *
     * @param type The type for which to check if it is a member of the same nest group.
     * @return {@code true} if this type and the supplied type are members of the same nest group.
     */
    boolean isNestMateOf(Class<?> type);

    /**
     * Checks if this type and the supplied type are members of the same nest group.
     *
     * @param typeDescription The type for which to check if it is a member of the same nest group.
     * @return {@code true} if this type and the supplied type are members of the same nest group.
     */
    boolean isNestMateOf(TypeDescription typeDescription);

    /**
     * Indicates if this type represents a compile-time constant, i.e. {@code int}, {@code long}, {@code float}, {@code double},
     * {@link String}, {@link Class} or {@code java.lang.invoke.MethodHandle} or {@code java.lang.invoke.MethodType}. Since Java 11's
     * *constantdynamic* any type can be considered a constant value; this method does however only consider classical compile time
     * constants.
     *
     * @return {@code true} if this type represents a compile-time constant.
     */
    boolean isCompileTimeConstant();

    /**
     * Returns the list of permitted direct subclasses if this class is a sealed class. Permitted subclasses might or might not be
     * resolvable, where unresolvable subclasses might also be missing from the list. For returned types, methods that return the
     * class's name will always be invokable without errors. If this type is not sealed, an empty list is returned. Note that an empty
     * list might also be returned for a sealed type, if no type permitted subtype is resolvable.
     *
     * @return The list of permitted subtypes or an empty list if this type is not sealed.
     */
    TypeList getPermittedSubtypes();

    /**
     * Returns {@code true} if this class is a sealed class that only permitts a specified range of subclasses.
     *
     * @return {@code true} if this class is a sealed class that only permitts a specified range of subclasses.
     */
    boolean isSealed();

    /**
     * Attempts to resolve the class file version of this type. If this description is not based on a class file
     * or if the class file version cannot be resolved, {@code null} is returned.
     *
     * @return This type's class file version or {@code null} if it cannot be resolved.
     */
    @MaybeNull
    ClassFileVersion getClassFileVersion();

    /**
     * <p>
     * Represents a generic type of the Java programming language. A non-generic {@link TypeDescription} is considered to be
     * a specialization of a generic type.
     * </p>
     * <p>
     * Note that annotations that are declared on an annotated type refer to any type annotations that are declared by this
     * generic type. For reading annotations of the erasure type, {@link TypeDefinition#asErasure()} must be called before.
     * </p>
     */
    interface Generic extends TypeDefinition, AnnotationSource {

        /**
         * A representation of the {@link Object} type.
         *
         * @deprecated Use {@link OfNonGenericType.ForLoadedType#of(Class)} instead.
         */
        @Deprecated
        Generic OBJECT = LazyProxy.of(Object.class);

        /**
         * A representation of the {@link Class} non-type.
         *
         * @deprecated Use {@link OfNonGenericType.ForLoadedType#of(Class)} instead.
         */
        @Deprecated
        Generic CLASS = LazyProxy.of(Class.class);

        /**
         * A representation of the {@code void} non-type.
         *
         * @deprecated Use {@link OfNonGenericType.ForLoadedType#of(Class)} instead.
         */
        @Deprecated
        Generic VOID = LazyProxy.of(void.class);

        /**
         * A representation of the {@link Annotation} type.
         *
         * @deprecated Use {@link OfNonGenericType.ForLoadedType#of(Class)} instead.J
         */
        @Deprecated
        Generic ANNOTATION = LazyProxy.of(Annotation.class);

        /**
         * Represents any undefined property representing a generic type description that is instead represented as {@code null} in order
         * to resemble the Java reflection API which returns {@code null} and is intuitive to many Java developers.
         */
        @AlwaysNull
        Generic UNDEFINED = null;

        /**
         * Returns this type as a raw type. This resembles calling {@code asErasure().asGenericType()}.
         *
         * @return This type as a raw type.
         */
        Generic asRawType();

        /**
         * <p>
         * Returns the upper bounds of this type. Any type with a well-defined upper bound is bound by at least one type. If no such
         * type is defined, the bound is implicitly {@link Object}.
         * </p>
         * <p>
         * Only non-symbolic type variables ({@link net.bytebuddy.description.type.TypeDefinition.Sort#VARIABLE}, and wildcard types
         * ({@link net.bytebuddy.description.type.TypeDefinition.Sort#WILDCARD}) have well-defined upper bounds. For other
         * types, an {@link IllegalStateException} is thrown.
         * </p>
         *
         * @return The upper bounds of this type.
         */
        TypeList.Generic getUpperBounds();

        /**
         * <p>
         * Returns the lower bounds of this type.
         * </p>
         * <p>
         * Only wildcard types ({@link Sort#WILDCARD}) define a lower bound. For other
         * types, an {@link IllegalStateException} is thrown.
         * </p>
         *
         * @return The lower bounds of this type.
         */
        TypeList.Generic getLowerBounds();

        /**
         * <p>
         * Returns the type arguments of this type.
         * </p>
         * <p>
         * Parameters are only well-defined for parameterized types ({@link Sort#PARAMETERIZED}).
         * For all other types, this method throws an {@link IllegalStateException}.
         * </p>
         *
         * @return A list of this type's type parameters.
         */
        TypeList.Generic getTypeArguments();

        /**
         * <p>
         * Returns the owner type of this type. A type's owner type describes a nested type's declaring type.
         * If it exists, the returned type can be a non-generic or parameterized type. If a class has no
         * declaring type, {@code null} is returned.
         * </p>
         * <p>
         * An owner type is only well-defined for parameterized types ({@link Sort#PARAMETERIZED}),
         * for non-generic types ({@link Sort#NON_GENERIC}) and for generic arrays ({@link Sort#GENERIC_ARRAY}).
         * For all other types, this method throws an {@link IllegalStateException}.
         * </p>
         *
         * @return This type's owner type or {@code null} if no owner type exists.
         */
        @MaybeNull
        Generic getOwnerType();

        /**
         * <p>
         * Returns the parameter binding of the supplied type variable.
         * </p>
         * <p>
         * This method must only be called for parameterized types ({@link Sort#PARAMETERIZED}). For all other types,
         * this method throws an {@link IllegalStateException}.
         * </p>
         *
         * @param typeVariable The type variable for which a value should be located.
         * @return The value that is bound to the supplied type variable or {@code null} if the type variable
         * is not bound by this parameterized type.
         */
        @MaybeNull
        Generic findBindingOf(Generic typeVariable);

        /**
         * Returns the source of this type variable. A type variable source is only well-defined for an attached type variable
         * ({@link Sort#VARIABLE}. For other types, this method
         * throws an {@link IllegalStateException}.
         *
         * @return This type's type variable source.
         */
        TypeVariableSource getTypeVariableSource();

        /**
         * Returns the symbol of this type variable. A symbol is only well-defined for type variables
         * ({@link Sort#VARIABLE}, {@link Sort#VARIABLE_SYMBOLIC}). For other types, this method
         * throws an {@link IllegalStateException}.
         *
         * @return This type's type variable symbol.
         */
        String getSymbol();

        /**
         * {@inheritDoc}
         */
        @MaybeNull
        Generic getComponentType();

        /**
         * {@inheritDoc}
         */
        FieldList<FieldDescription.InGenericShape> getDeclaredFields();

        /**
         * {@inheritDoc}
         */
        MethodList<MethodDescription.InGenericShape> getDeclaredMethods();

        /**
         * {@inheritDoc}
         */
        RecordComponentList<RecordComponentDescription.InGenericShape> getRecordComponents();

        /**
         * Applies a visitor to this generic type description.
         *
         * @param visitor The visitor to apply.
         * @param <T>     The value that this visitor yields.
         * @return The visitor's return value.
         */
        <T> T accept(Visitor<T> visitor);

        /**
         * A visitor that can be applied to a {@link Generic} for differentiating on the sort of the visited type.
         *
         * @param <T> The visitor's return value's type.
         */
        interface Visitor<T> {

            /**
             * Visits a generic array type ({@link Sort#GENERIC_ARRAY}).
             *
             * @param genericArray The generic array type.
             * @return The visitor's return value.
             */
            T onGenericArray(Generic genericArray);

            /**
             * Visits a wildcard ({@link Sort#WILDCARD}).
             *
             * @param wildcard The wildcard.
             * @return The visitor's return value.
             */
            T onWildcard(Generic wildcard);

            /**
             * Visits a parameterized type ({@link Sort#PARAMETERIZED}).
             *
             * @param parameterizedType The generic array type.
             * @return The visitor's return value.
             */
            T onParameterizedType(Generic parameterizedType);

            /**
             * Visits a type variable ({@link Sort#VARIABLE}, {@link Sort#VARIABLE_SYMBOLIC}).
             *
             * @param typeVariable The generic array type.
             * @return The visitor's return value.
             */
            T onTypeVariable(Generic typeVariable);

            /**
             * Visits a non-generic type ({@link Sort#NON_GENERIC}).
             *
             * @param typeDescription The non-generic type.
             * @return The visitor's return value.
             */
            T onNonGenericType(Generic typeDescription);

            /**
             * A non-operational generic type visitor. Any visited type is returned in its existing form.
             */
            enum NoOp implements Visitor<Generic> {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Generic onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A visitor that returns the erasure of any visited type. For wildcard types, an exception is thrown.
             */
            enum TypeErasing implements Visitor<Generic> {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Generic onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A visitor that generalizes all reference types to {@link Object} but retains primitive types. Arrays
             * are retained as such.
             */
            enum Generalizing implements Visitor<Generic> {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public Generic onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public Generic onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A visitor that strips all type annotations of all types.
             */
            enum AnnotationStripper implements Visitor<Generic> {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public Generic onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public Generic onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Representation of a type variable without annotations.
                 */
                protected static class NonAnnotatedTypeVariable extends OfTypeVariable {

                    /**
                     * The represented type variable.
                     */
                    private final Generic typeVariable;

                    /**
                     * Creates a new non-annotated type variable.
                     *
                     * @param typeVariable The represented type variable.
                     */
                    protected NonAnnotatedTypeVariable(Generic typeVariable) {
                        this.typeVariable = typeVariable;
                    }

                    public TypeList.Generic getUpperBounds() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeVariableSource getTypeVariableSource() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public String getSymbol() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A visitor that determines the direct assignability of a type to another generic type. This visitor only checks
             * for strict assignability and does not perform any form of boxing or primitive type widening that are allowed
             * in the Java language.
             */
            enum Assigner implements Visitor<Assigner.Dispatcher> {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Dispatcher onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Dispatcher onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Dispatcher onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Dispatcher onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Dispatcher onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A dispatcher that allows to check if the visited generic type is assignable to the supplied type.
                 */
                public interface Dispatcher {

                    /**
                     * Checks if the represented type is a super type of the type that is supplied as an argument.
                     *
                     * @param typeDescription The type to check for being assignable to the represented type.
                     * @return {@code true} if the represented type is assignable to the supplied type.
                     */
                    boolean isAssignableFrom(Generic typeDescription);

                    /**
                     * An abstract base implementation of a dispatcher that forwards the decision to a visitor implementation.
                     */
                    abstract class AbstractBase implements Dispatcher, Visitor<Boolean> {

                        public boolean isAssignableFrom(Generic typeDescription) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A dispatcher for checking the assignability of a non-generic type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    class ForNonGenericType extends AbstractBase {

                        /**
                         * The description of the type to which another type is assigned.
                         */
                        private final TypeDescription typeDescription;

                        /**
                         * Creates a new dispatcher of a non-generic type.
                         *
                         * @param typeDescription The description of the type to which another type is assigned.
                         */
                        protected ForNonGenericType(TypeDescription typeDescription) {
                            this.typeDescription = typeDescription;
                        }

                        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                        public Boolean onGenericArray(Generic genericArray) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onWildcard(Generic wildcard) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onParameterizedType(Generic parameterizedType) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onTypeVariable(Generic typeVariable) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onNonGenericType(Generic typeDescription) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A dispatcher for checking the assignability of a type variable.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    class ForTypeVariable extends AbstractBase {

                        /**
                         * The description of the type variable to which another type is assigned.
                         */
                        private final Generic typeVariable;

                        /**
                         * Creates a new dispatcher of a type variable.
                         *
                         * @param typeVariable The description of the type variable to which another type is assigned.
                         */
                        protected ForTypeVariable(Generic typeVariable) {
                            this.typeVariable = typeVariable;
                        }

                        public Boolean onGenericArray(Generic genericArray) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onWildcard(Generic wildcard) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onParameterizedType(Generic parameterizedType) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onTypeVariable(Generic typeVariable) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onNonGenericType(Generic typeDescription) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * A dispatcher for checking the assignability of a parameterized type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    class ForParameterizedType extends AbstractBase {

                        /**
                         * The parameterized type to which another type is assigned.
                         */
                        private final Generic parameterizedType;

                        /**
                         * Creates a new dispatcher for checking the assignability of a parameterized type.
                         *
                         * @param parameterizedType The parameterized type to which another type is assigned.
                         */
                        protected ForParameterizedType(Generic parameterizedType) {
                            this.parameterizedType = parameterizedType;
                        }

                        public Boolean onGenericArray(Generic genericArray) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onWildcard(Generic wildcard) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onParameterizedType(Generic parameterizedType) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onTypeVariable(Generic typeVariable) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onNonGenericType(Generic typeDescription) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        /**
                         * An assigner for a parameter of a parameterized type.
                         */
                        protected enum ParameterAssigner implements Visitor<Dispatcher> {

                            /**
                             * The singleton instance.
                             */
                            INSTANCE;

                            public Dispatcher onGenericArray(Generic genericArray) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public Dispatcher onWildcard(Generic wildcard) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public Dispatcher onParameterizedType(Generic parameterizedType) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public Dispatcher onTypeVariable(Generic typeVariable) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            public Dispatcher onNonGenericType(Generic typeDescription) {
                                throw new UnsupportedOperationException("STUB: not implemented");
                            }

                            /**
                             * A dispatcher for an invariant parameter of a parameterized type, i.e. a type without a wildcard.
                             */
                            @HashCodeAndEqualsPlugin.Enhance
                            protected static class InvariantBinding implements Dispatcher {

                                /**
                                 * The invariant type of the parameter.
                                 */
                                private final Generic typeDescription;

                                /**
                                 * Creates a new dispatcher for an invariant parameter of a parameterized type.
                                 *
                                 * @param typeDescription The invariant type of the parameter.
                                 */
                                protected InvariantBinding(Generic typeDescription) {
                                    this.typeDescription = typeDescription;
                                }

                                public boolean isAssignableFrom(Generic typeDescription) {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }
                            }

                            /**
                             * A dispatcher for an covariant parameter of a parameterized type, i.e. a type that is the lower bound of a wildcard.
                             */
                            @HashCodeAndEqualsPlugin.Enhance
                            protected static class CovariantBinding implements Dispatcher {

                                /**
                                 * The lower bound type of a covariant parameter.
                                 */
                                private final Generic upperBound;

                                /**
                                 * Creates a new dispatcher for covariant parameter of a parameterized type.
                                 *
                                 * @param upperBound The upper bound type of a covariant parameter.
                                 */
                                protected CovariantBinding(Generic upperBound) {
                                    this.upperBound = upperBound;
                                }

                                public boolean isAssignableFrom(Generic typeDescription) {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }
                            }

                            /**
                             * A dispatcher for an contravariant parameter of a parameterized type, i.e. a type that is the lower bound of a wildcard.
                             */
                            @HashCodeAndEqualsPlugin.Enhance
                            protected static class ContravariantBinding implements Dispatcher {

                                /**
                                 * The lower bound type of a contravariant parameter.
                                 */
                                private final Generic lowerBound;

                                /**
                                 * Creates a new dispatcher for contravariant parameter of a parameterized type.
                                 *
                                 * @param lowerBound The lower bound type of a contravariant parameter.
                                 */
                                protected ContravariantBinding(Generic lowerBound) {
                                    this.lowerBound = lowerBound;
                                }

                                public boolean isAssignableFrom(Generic typeDescription) {
                                    throw new UnsupportedOperationException("STUB: not implemented");
                                }
                            }
                        }
                    }

                    /**
                     * A dispatcher for checking the assignability of a generic array type.
                     */
                    @HashCodeAndEqualsPlugin.Enhance
                    class ForGenericArray extends AbstractBase {

                        /**
                         * The generic array type to which another type is assigned.
                         */
                        private final Generic genericArray;

                        /**
                         * Creates a new dispatcher for checking the assignability of a generic array type.
                         *
                         * @param genericArray The generic array type to which another type is assigned.
                         */
                        protected ForGenericArray(Generic genericArray) {
                            this.genericArray = genericArray;
                        }

                        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                        public Boolean onGenericArray(Generic genericArray) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onWildcard(Generic wildcard) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onParameterizedType(Generic parameterizedType) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Boolean onTypeVariable(Generic typeVariable) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                        public Boolean onNonGenericType(Generic typeDescription) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }
            }

            /**
             * A validator for Java types that are defined for a specified type use within a Java class file.
             */
            enum Validator implements Visitor<Boolean> {

                /**
                 * A validator for checking a type's non-null super class.
                 */
                SUPER_CLASS(false, false, false, false) {

                    public Boolean onNonGenericType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Boolean onParameterizedType(Generic parameterizedType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A validator for an interface type.
                 */
                INTERFACE(false, false, false, false) {

                    public Boolean onNonGenericType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Boolean onParameterizedType(Generic parameterizedType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A validator for a type variable.
                 */
                TYPE_VARIABLE(false, false, true, false),
                /**
                 * A validator for a field type.
                 */
                FIELD(true, true, true, false),
                /**
                 * A validator for a method return type.
                 */
                METHOD_RETURN(true, true, true, true),
                /**
                 * A validator for a method parameter type.
                 */
                METHOD_PARAMETER(true, true, true, false),
                /**
                 * A validator for a method exception type.
                 */
                EXCEPTION(false, false, true, false) {

                    public Boolean onParameterizedType(Generic parameterizedType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Boolean onTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Boolean onNonGenericType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A validator for a method receiver type.
                 */
                RECEIVER(false, false, false, false);

                /**
                 * {@code true} if this validator accepts array types.
                 */
                private final boolean acceptsArray;

                /**
                 * {@code true} if this validator accepts primitive types.
                 */
                private final boolean acceptsPrimitive;

                /**
                 * {@code true} if this validator accepts type variables.
                 */
                private final boolean acceptsVariable;

                /**
                 * {@code true} if this validator accepts the {@code void} type.
                 */
                private final boolean acceptsVoid;

                /**
                 * Creates a new validator.
                 *
                 * @param acceptsArray     {@code true} if this validator accepts array types.
                 * @param acceptsPrimitive {@code true} if this validator accepts primitive types.
                 * @param acceptsVariable  {@code true} if this validator accepts type variables.
                 * @param acceptsVoid      {@code true} if this validator accepts the {@code void} type.
                 */
                Validator(boolean acceptsArray, boolean acceptsPrimitive, boolean acceptsVariable, boolean acceptsVoid) {
                    this.acceptsArray = acceptsArray;
                    this.acceptsPrimitive = acceptsPrimitive;
                    this.acceptsVariable = acceptsVariable;
                    this.acceptsVoid = acceptsVoid;
                }

                public Boolean onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Boolean onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Boolean onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Boolean onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Boolean onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A type validator for checking type annotations.
                 */
                public enum ForTypeAnnotations implements Visitor<Boolean> {

                    /**
                     * The singleton instance.
                     */
                    INSTANCE;

                    /**
                     * The name of the {@code ElementType#TYPE_USE} element.
                     */
                    private static final String TYPE_USE = "TYPE_USE";

                    /**
                     * The name of the {@code ElementType#TYPE_PARAMETER} element.
                     */
                    private static final String TYPE_PARAMETER = "TYPE_PARAMETER";

                    public static boolean ofFormalTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                    public Boolean onGenericArray(Generic genericArray) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Boolean onWildcard(Generic wildcard) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Boolean onParameterizedType(Generic parameterizedType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Boolean onTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                    public Boolean onNonGenericType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * Checks if the supplied type's type annotations are valid.
                     *
                     * @param typeDescription The type to validate.
                     * @return {@code true} if the supplied type's type annotations are valid.
                     */
                    private boolean isValid(Generic typeDescription) {
                        Set<TypeDescription> annotationTypes = new HashSet<TypeDescription>();
                        for (AnnotationDescription annotationDescription : typeDescription.getDeclaredAnnotations()) {
                            if (!annotationDescription.isSupportedOn(TYPE_USE) || !annotationTypes.add(annotationDescription.getAnnotationType())) {
                                return false;
                            }
                        }
                        return true;
                    }
                }
            }

            /**
             * A visitor that reifies type descriptions if they represent raw types.
             */
            enum Reifying implements Visitor<Generic> {

                /**
                 * A visitor that reifies non-generic types if they represent raw types. This visitor should be applied when
                 * visiting a potential raw type.
                 */
                INITIATING {

                    public Generic onParameterizedType(Generic parameterizedType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A visitor that reifies non-generic types if they represent raw types or are parameterized types. This visitor
                 * should only be applied when a type was inherited from a reified type.
                 */
                INHERITING {

                    public Generic onParameterizedType(Generic parameterizedType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ;

                public Generic onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * Visits a generic type and appends the discovered type to the supplied signature visitor.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForSignatureVisitor implements Visitor<SignatureVisitor> {

                /**
                 * Index of a {@link String}'s only character to improve code readability.
                 */
                private static final int ONLY_CHARACTER = 0;

                /**
                 * The signature visitor that receives the discovered generic type.
                 */
                protected final SignatureVisitor signatureVisitor;

                /**
                 * Creates a new visitor for the given signature visitor.
                 *
                 * @param signatureVisitor The signature visitor that receives the discovered generic type.
                 */
                public ForSignatureVisitor(SignatureVisitor signatureVisitor) {
                    this.signatureVisitor = signatureVisitor;
                }

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public SignatureVisitor onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public SignatureVisitor onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Visits a type which might define an owner type.
                 *
                 * @param ownableType The visited generic type.
                 */
                private void onOwnableType(Generic ownableType) {
                    Generic ownerType = ownableType.getOwnerType();
                    if (ownerType != null && ownerType.getSort().isParameterized()) {
                        onOwnableType(ownerType);
                        signatureVisitor.visitInnerClassType(ownableType.asErasure().getSimpleName());
                    } else {
                        signatureVisitor.visitClassType(ownableType.asErasure().getInternalName());
                    }
                    for (Generic typeArgument : ownableType.getTypeArguments()) {
                        typeArgument.accept(new OfTypeArgument(signatureVisitor));
                    }
                }

                public SignatureVisitor onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public SignatureVisitor onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Visits a parameter while visiting a generic type for delegating discoveries to a signature visitor.
                 */
                protected static class OfTypeArgument extends ForSignatureVisitor {

                    /**
                     * Creates a new parameter visitor.
                     *
                     * @param signatureVisitor The signature visitor which is notified over visited types.
                     */
                    protected OfTypeArgument(SignatureVisitor signatureVisitor) {
                        super(signatureVisitor);
                    }

                    public SignatureVisitor onWildcard(Generic wildcard) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor onGenericArray(Generic genericArray) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor onParameterizedType(Generic parameterizedType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor onTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public SignatureVisitor onNonGenericType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * An abstract implementation of a visitor that substitutes generic types by replacing (nested)
             * type variables and/or non-generic component types.
             */
            abstract class Substitutor implements Visitor<Generic> {

                public Generic onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public Generic onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public Generic onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * Visits a simple, non-generic type, i.e. either a component type of an array or a non-array type.
                 *
                 * @param typeDescription The type that is visited.
                 * @return The substituted type.
                 */
                protected abstract Generic onSimpleType(Generic typeDescription);

                /**
                 * A {@link Substitutor} that only substitutes type variables but fully preserves non-generic type definitions.
                 */
                public abstract static class WithoutTypeSubstitution extends Substitutor {

                    public Generic onNonGenericType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected Generic onSimpleType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A substitutor that attaches type variables to a type variable source and replaces representations of
                 * {@link TargetType} with a given declaring type.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class ForAttachment extends Substitutor {

                    /**
                     * The declaring type which is filled in for {@link TargetType}.
                     */
                    private final TypeDescription declaringType;

                    /**
                     * The source which is used for locating type variables.
                     */
                    private final TypeVariableSource typeVariableSource;

                    /**
                     * Creates a visitor for attaching type variables.
                     *
                     * @param declaringType      The declaring type which is filled in for {@link TargetType} in its erased form.
                     * @param typeVariableSource The source which is used for locating type variables.
                     */
                    protected ForAttachment(TypeDefinition declaringType, TypeVariableSource typeVariableSource) {
                        this(declaringType.asErasure(), typeVariableSource);
                    }

                    /**
                     * Creates a visitor for attaching type variables.
                     *
                     * @param declaringType      The declaring type which is filled in for {@link TargetType}.
                     * @param typeVariableSource The source which is used for locating type variables.
                     */
                    protected ForAttachment(TypeDescription declaringType, TypeVariableSource typeVariableSource) {
                        this.declaringType = declaringType;
                        this.typeVariableSource = typeVariableSource;
                    }

                    public static ForAttachment of(TypeDescription typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming declaring type for type member.")
                    public static ForAttachment of(FieldDescription fieldDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public static ForAttachment of(MethodDescription methodDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public static ForAttachment of(ParameterDescription parameterDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public static ForAttachment of(RecordComponentDescription recordComponentDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Generic onTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected Generic onSimpleType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A visitor for detaching a type from its declaration context by detaching type variables. This is achieved by
                 * detaching type variables and by replacing the declaring type which is identified by a provided {@link ElementMatcher}
                 * with {@link TargetType}.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class ForDetachment extends Substitutor {

                    /**
                     * A type matcher for identifying the declaring type.
                     */
                    private final ElementMatcher<? super TypeDescription> typeMatcher;

                    /**
                     * Creates a visitor for detaching a type.
                     *
                     * @param typeMatcher A type matcher for identifying the declaring type.
                     */
                    public ForDetachment(ElementMatcher<? super TypeDescription> typeMatcher) {
                        this.typeMatcher = typeMatcher;
                    }

                    public static Visitor<Generic> of(TypeDefinition typeDefinition) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Generic onTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected Generic onSimpleType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A visitor for binding type variables to their values.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class ForTypeVariableBinding extends WithoutTypeSubstitution {

                    /**
                     * The parameterized type for which type variables are bound.
                     */
                    private final Generic parameterizedType;

                    /**
                     * Creates a new visitor for binding a parameterized type's type arguments to its type variables.
                     *
                     * @param parameterizedType The parameterized type for which type variables are bound.
                     */
                    protected ForTypeVariableBinding(Generic parameterizedType) {
                        this.parameterizedType = parameterizedType;
                    }

                    public Generic onTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * Substitutes a type variable, either with a new binding if the variable is defined by a type or with a
                     * retained type variable if the variable is defined by a method.
                     */
                    @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                    protected class TypeVariableSubstitutor implements TypeVariableSource.Visitor<Generic> {

                        /**
                         * The discovered type variable.
                         */
                        private final Generic typeVariable;

                        /**
                         * Creates a new type variable substitutor.
                         *
                         * @param typeVariable The discovered type variable.
                         */
                        protected TypeVariableSubstitutor(Generic typeVariable) {
                            this.typeVariable = typeVariable;
                        }

                        public Generic onType(TypeDescription typeDescription) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public Generic onMethod(MethodDescription.InDefinedShape methodDescription) {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }

                    /**
                     * Implementation of a type variable on a method that is not substituted.
                     */
                    protected class RetainedMethodTypeVariable extends OfTypeVariable {

                        /**
                         * The discovered type variable.
                         */
                        private final Generic typeVariable;

                        /**
                         * Creates a new retained type variable.
                         *
                         * @param typeVariable The discovered type variable.
                         */
                        protected RetainedMethodTypeVariable(Generic typeVariable) {
                            this.typeVariable = typeVariable;
                        }

                        public TypeList.Generic getUpperBounds() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public TypeVariableSource getTypeVariableSource() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public String getSymbol() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }

                        public AnnotationList getDeclaredAnnotations() {
                            throw new UnsupportedOperationException("STUB: not implemented");
                        }
                    }
                }

                /**
                 * A substitutor that normalizes a token to represent all {@link TargetType} by a given type and that symbolizes all type variables.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class ForTokenNormalization extends Substitutor {

                    /**
                     * The type description to substitute all {@link TargetType} representations with.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * Creates a new token normalization visitor.
                     *
                     * @param typeDescription The type description to substitute all {@link TargetType}
                     */
                    public ForTokenNormalization(TypeDescription typeDescription) {
                        this.typeDescription = typeDescription;
                    }

                    @Override
                    protected Generic onSimpleType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Generic onTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A substitutor that replaces a type description with an equal type description.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class ForReplacement extends Substitutor {

                    /**
                     * The type description to substitute.
                     */
                    private final TypeDescription typeDescription;

                    /**
                     * Creates a new substitutor for a type description replacement.
                     *
                     * @param typeDescription The type description to substitute.
                     */
                    public ForReplacement(TypeDescription typeDescription) {
                        this.typeDescription = typeDescription;
                    }

                    public Generic onTypeVariable(Generic typeVariable) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    protected Generic onSimpleType(Generic typeDescription) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A visitor that transforms any type into a raw type if declaring type is generified. If the declaring type is
             * not generified, the original type description is returned.
             */
            class ForRawType implements Visitor<Generic> {

                /**
                 * The type description that is potentially a raw type.
                 */
                private final TypeDescription declaringType;

                /**
                 * Creates a visitor for representing declared types of a potentially raw type.
                 *
                 * @param declaringType The type description that is potentially a raw type.
                 */
                public ForRawType(TypeDescription declaringType) {
                    this.declaringType = declaringType;
                }

                public Generic onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A visitor that reduces a detached generic type to its erasure.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class Reducing implements Visitor<TypeDescription> {

                /**
                 * The generic type's declaring type.
                 */
                private final TypeDescription declaringType;

                /**
                 * Any type variables that are directly declared by the member that declares the type being reduced.
                 */
                private final List<? extends TypeVariableToken> typeVariableTokens;

                /**
                 * Creates a new reducing type visitor.
                 *
                 * @param declaringType     The generic type's declaring type.
                 * @param typeVariableToken Any type variables that are directly declared by the member that declares the type being reduced.
                 */
                public Reducing(TypeDescription declaringType, TypeVariableToken... typeVariableToken) {
                    this(declaringType, Arrays.asList(typeVariableToken));
                }

                /**
                 * Creates a new reducing type visitor.
                 *
                 * @param declaringType      The generic type's declaring type.
                 * @param typeVariableTokens Any type variables that are directly declared by the member that declares the type being reduced.
                 */
                public Reducing(TypeDescription declaringType, List<? extends TypeVariableToken> typeVariableTokens) {
                    this.declaringType = declaringType;
                    this.typeVariableTokens = typeVariableTokens;
                }

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public TypeDescription onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * An annotation reader is responsible for lazily evaluating type annotations if this language
         * feature is available on the current JVM.
         */
        interface AnnotationReader {

            /**
             * Resolves the underlying {@link AnnotatedElement}.
             *
             * @return The underlying annotated element.
             */
            AnnotatedElement resolve();

            /**
             * Returns the underlying type annotations as a list.
             *
             * @return The underlying type annotations as a list.
             */
            AnnotationList asList();

            /**
             * Returns a reader for type annotations of an represented element's wildcard upper bound.
             *
             * @param index The wildcard bound's index.
             * @return An annotation reader for the underlying annotated upper bound.
             */
            AnnotationReader ofWildcardUpperBoundType(int index);

            /**
             * Returns a reader for type annotations of an represented element's wildcard lower bound.
             *
             * @param index The wildcard bound's index.
             * @return An annotation reader for the underlying annotated lower bound.
             */
            AnnotationReader ofWildcardLowerBoundType(int index);

            /**
             * Returns a reader for type annotations of a type variable's bound.
             *
             * @param index The bound's index.
             * @return An annotation reader for the underlying annotated bound.
             */
            AnnotationReader ofTypeVariableBoundType(int index);

            /**
             * Returns a reader for type annotations of a parameterized type's type argument.
             *
             * @param index The bound's index.
             * @return An annotation reader for the underlying annotated bound..
             */
            AnnotationReader ofTypeArgument(int index);

            /**
             * <p>
             * Returns a reader for type annotations of a parameterized type's owner type.
             * </p>
             * <p>
             * <b>Important</b>: This feature is not currently implemented by the Java reflection API.
             * </p>
             *
             * @return An annotation reader for the underlying owner type.
             */
            AnnotationReader ofOwnerType();

            /**
             * <p>
             * Returns a reader for type annotations of an inner class type's outer type.
             * </p>
             * <p>
             * <b>Important</b>: This feature is not currently implemented by the Java reflection API.
             * </p>
             *
             * @return An annotation reader for the underlying owner type.
             */
            AnnotationReader ofOuterClass();

            /**
             * Returns a reader for type annotations of an array's component type.
             *
             * @return An annotation reader for the underlying component type.
             */
            AnnotationReader ofComponentType();

            /**
             * A non-operational annotation reader.
             */
            enum NoOp implements AnnotationReader, AnnotatedElement {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public AnnotatedElement resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList asList() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofWildcardUpperBoundType(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofWildcardLowerBoundType(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofTypeVariableBoundType(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofTypeArgument(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofOuterClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean isAnnotationPresent(Class<? extends Annotation> annotationClass) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public <T extends Annotation> T getAnnotation(Class<T> annotationClass) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Annotation[] getAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Annotation[] getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A delegating annotation reader that delegates all invocations to an annotation reader that wraps the previous one.
             */
            abstract class Delegator implements AnnotationReader {

                @AccessControllerPlugin.Enhance
                static <T> T doPrivileged(PrivilegedAction<T> action) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofWildcardUpperBoundType(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofWildcardLowerBoundType(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofTypeVariableBoundType(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofTypeArgument(int index) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofOuterClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationReader ofComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList asList() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A simple delegator for a given {@link AnnotatedElement}.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class Simple extends Delegator {

                    /**
                     * The represented {@link AnnotatedElement}.
                     */
                    private final AnnotatedElement annotatedElement;

                    /**
                     * Creates a new simple delegator.
                     *
                     * @param annotatedElement The represented {@link AnnotatedElement}.
                     */
                    public Simple(AnnotatedElement annotatedElement) {
                        this.annotatedElement = annotatedElement;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A chained delegator that bases its result on an underlying annotation reader.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected abstract static class Chained extends Delegator {

                    /**
                     * The underlying annotation reader.
                     */
                    protected final AnnotationReader annotationReader;

                    /**
                     * Creates a new chained annotation reader.
                     *
                     * @param annotationReader The underlying annotation reader.
                     */
                    protected Chained(AnnotationReader annotationReader) {
                        this.annotationReader = annotationReader;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * Resolves the type annotations from a given annotated element into the annotated element that this instance represents.
                     *
                     * @param annotatedElement The original annotated element.
                     * @return The resolved annotated element.
                     */
                    protected abstract AnnotatedElement resolve(AnnotatedElement annotatedElement);
                }

                /**
                 * A delegating annotation reader for an annotated type variable.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                public static class ForLoadedTypeVariable extends Delegator {

                    /**
                     * The represented type variable.
                     */
                    private final TypeVariable<?> typeVariable;

                    /**
                     * Creates a new annotation reader for the given type variable.
                     *
                     * @param typeVariable The represented type variable.
                     */
                    public ForLoadedTypeVariable(TypeVariable<?> typeVariable) {
                        this.typeVariable = typeVariable;
                    }

                    @SuppressFBWarnings(value = "BC_VACUOUS_INSTANCEOF", justification = "Cast is required for JVMs before Java 8.")
                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationReader ofTypeVariableBoundType(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A delegating annotation reader for an annotated super type.
                 */
                @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                public static class ForLoadedSuperClass extends Delegator {

                    /**
                     * The represented type.
                     */
                    private final Class<?> type;

                    /**
                     * Creates a new annotation reader for an annotated super type.
                     *
                     * @param type The represented type.
                     */
                    public ForLoadedSuperClass(Class<?> type) {
                        this.type = type;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A delegating annotation reader for an annotated interface type.
                 */
                @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                public static class ForLoadedInterface extends Delegator {

                    /**
                     * The represented interface type.
                     */
                    private final Class<?> type;

                    /**
                     * The interface type's index.
                     */
                    private final int index;

                    /**
                     * Creates a new annotation reader for an annotated interface type.
                     *
                     * @param type  The represented interface type.
                     * @param index The interface type's index.
                     */
                    public ForLoadedInterface(Class<?> type, int index) {
                        this.type = type;
                        this.index = index;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A delegating annotation reader for an annotated field variable.
                 */
                @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                public static class ForLoadedField extends Delegator {

                    /**
                     * A dispatcher for interacting with {@link Field}.
                     */
                    protected static final Dispatcher DISPATCHER = doPrivileged(JavaDispatcher.of(Dispatcher.class));

                    /**
                     * The represented field.
                     */
                    private final Field field;

                    /**
                     * Creates a new annotation reader for an annotated field type.
                     *
                     * @param field The represented field.
                     */
                    public ForLoadedField(Field field) {
                        this.field = field;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A dispatcher for interacting with {@link Field}.
                     */
                    @JavaDispatcher.Proxied("java.lang.reflect.Field")
                    protected interface Dispatcher {

                        /**
                         * Resolves the supplied method's annotated field type.
                         *
                         * @param field The field for which to resolve the annotated type.
                         * @return The field type annotations or {@code null} if this feature is not supported.
                         */
                        @MaybeNull
                        @JavaDispatcher.Defaults
                        AnnotatedElement getAnnotatedType(Field field);
                    }
                }

                /**
                 * A delegating annotation reader for an annotated return variable.
                 */
                @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                public static class ForLoadedMethodReturnType extends Delegator {

                    /**
                     * A dispatcher for interacting with {@link Method}.
                     */
                    protected static final Dispatcher DISPATCHER = doPrivileged(JavaDispatcher.of(Dispatcher.class));

                    /**
                     * The represented method.
                     */
                    private final Method method;

                    /**
                     * Creates a new annotation reader for an annotated return type.
                     *
                     * @param method The represented method.
                     */
                    public ForLoadedMethodReturnType(Method method) {
                        this.method = method;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A dispatcher for interacting with {@link Method}.
                     */
                    @JavaDispatcher.Proxied("java.lang.reflect.Method")
                    protected interface Dispatcher {

                        /**
                         * Resolves the supplied method's annotated return type.
                         *
                         * @param method The executable for which to resolve the annotated return type.
                         * @return The return type annotations or {@code null} if this feature is not supported.
                         */
                        @MaybeNull
                        @JavaDispatcher.Defaults
                        AnnotatedElement getAnnotatedReturnType(Method method);
                    }
                }

                /**
                 * A delegating annotation reader for an annotated parameter variable.
                 */
                @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                public static class ForLoadedExecutableParameterType extends Delegator {

                    /**
                     * A dispatcher for interacting with {@code java.lang.reflect.Executable}.
                     */
                    protected static final Dispatcher DISPATCHER = doPrivileged(JavaDispatcher.of(Dispatcher.class));

                    /**
                     * The represented executable.
                     */
                    private final AccessibleObject executable;

                    /**
                     * The type argument's index.
                     */
                    private final int index;

                    /**
                     * Creates a new annotation reader for an annotated type argument type.
                     *
                     * @param executable The represented executable.
                     * @param index      The type argument's index.
                     */
                    public ForLoadedExecutableParameterType(AccessibleObject executable, int index) {
                        this.executable = executable;
                        this.index = index;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A type for interacting with {@code java.lang.reflect.Executable}.
                     */
                    @JavaDispatcher.Proxied("java.lang.reflect.Executable")
                    protected interface Dispatcher {

                        /**
                         * Resolves the supplied {@code java.lang.reflect.Executable}'s annotated parameter types.
                         *
                         * @param executable The executable for which to resolve its annotated parameter types.
                         * @return An array of parameter type annotations or an empty array if this feature is not supported.
                         */
                        @JavaDispatcher.Defaults
                        AnnotatedElement[] getAnnotatedParameterTypes(Object executable);
                    }
                }

                /**
                 * A delegating annotation reader for an annotated exception variable.
                 */
                @HashCodeAndEqualsPlugin.Enhance(includeSyntheticFields = true)
                public static class ForLoadedExecutableExceptionType extends Delegator {

                    /**
                     * A dispatcher for interacting with {@code java.lang.reflect.Executable}.
                     */
                    protected static final Dispatcher DISPATCHER = doPrivileged(JavaDispatcher.of(Dispatcher.class));

                    /**
                     * The represented executable.
                     */
                    private final AccessibleObject executable;

                    /**
                     * The exception type's index.
                     */
                    private final int index;

                    /**
                     * Creates a new annotation reader for an annotated exception type.
                     *
                     * @param executable The represented executable.
                     * @param index      The exception type's index.
                     */
                    public ForLoadedExecutableExceptionType(AccessibleObject executable, int index) {
                        this.executable = executable;
                        this.index = index;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A proxy type for interacting with {@code java.lang.reflect.Executable}.
                     */
                    @JavaDispatcher.Proxied("java.lang.reflect.Executable")
                    protected interface Dispatcher {

                        /**
                         * Resolves the supplied {@code java.lang.reflect.Executable}'s annotated exception types.
                         *
                         * @param executable The executable for which to resolve its annotated exception types.
                         * @return An array of exception type annotations or an empty array if this feature is not supported.
                         */
                        @JavaDispatcher.Defaults
                        AnnotatedElement[] getAnnotatedExceptionTypes(Object executable);
                    }
                }

                /**
                 * An annotation reader for a {@code java.lang.reflect.RecordComponent}.
                 */
                public static class ForLoadedRecordComponent extends Delegator {

                    /**
                     * The represented {@code java.lang.reflect.RecordComponent}.
                     */
                    private final Object recordComponent;

                    /**
                     * Creates a new annotation reader for a {@code java.lang.reflect.RecordComponent}.
                     *
                     * @param recordComponent The represented {@code java.lang.reflect.RecordComponent}.
                     */
                    public ForLoadedRecordComponent(Object recordComponent) {
                        this.recordComponent = recordComponent;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A chained annotation reader for reading a wildcard type's upper bound type.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForWildcardUpperBoundType extends Delegator.Chained {

                /**
                 * A proxy to interact with {@code java.lang.reflect.AnnotatedWildcardType}.
                 */
                private static final AnnotatedWildcardType ANNOTATED_WILDCARD_TYPE = doPrivileged(JavaDispatcher.of(AnnotatedWildcardType.class));

                /**
                 * The wildcard bound's index.
                 */
                private final int index;

                /**
                 * Creates a chained annotation reader for reading a upper-bound wildcard's bound type.
                 *
                 * @param annotationReader The annotation reader from which to delegate.
                 * @param index            The wildcard bound's index.
                 */
                protected ForWildcardUpperBoundType(AnnotationReader annotationReader, int index) {
                    super(annotationReader);
                    this.index = index;
                }

                @Override
                protected AnnotatedElement resolve(AnnotatedElement annotatedElement) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A proxy to interact with {@code java.lang.reflect.AnnotatedWildcardType}.
                 */
                @JavaDispatcher.Proxied("java.lang.reflect.AnnotatedWildcardType")
                protected interface AnnotatedWildcardType {

                    /**
                     * Returns {@code true} if the supplied instance implements {@code java.lang.reflect.AnnotatedWildcardType}.
                     *
                     * @param value The annotated element to consider.
                     * @return {@code true} if the supplied instance is of type {@code java.lang.reflect.AnnotatedWildcardType}.
                     */
                    @JavaDispatcher.Instance
                    boolean isInstance(AnnotatedElement value);

                    /**
                     * Returns the supplied annotated element's annotated upper bounds.
                     *
                     * @param value The annotated element to resolve.
                     * @return An array of annotated upper bounds for the supplied annotated elements.
                     */
                    AnnotatedElement[] getAnnotatedUpperBounds(AnnotatedElement value);
                }
            }

            /**
             * A chained annotation reader for reading a wildcard type's lower bound type.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForWildcardLowerBoundType extends Delegator.Chained {

                /**
                 * A dispatcher to interact with {@code java.lang.reflect.AnnotatedWildcardType}.
                 */
                private static final AnnotatedWildcardType ANNOTATED_WILDCARD_TYPE = doPrivileged(JavaDispatcher.of(AnnotatedWildcardType.class));

                /**
                 * The wildcard bound's index.
                 */
                private final int index;

                /**
                 * Creates a chained annotation reader for reading a lower-bound wildcard's bound type.
                 *
                 * @param annotationReader The annotation reader from which to delegate.
                 * @param index            The wildcard bound's index.
                 */
                protected ForWildcardLowerBoundType(AnnotationReader annotationReader, int index) {
                    super(annotationReader);
                    this.index = index;
                }

                @Override
                protected AnnotatedElement resolve(AnnotatedElement annotatedElement) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A proxy to interact with {@code java.lang.reflect.AnnotatedWildcardType}.
                 */
                @JavaDispatcher.Proxied("java.lang.reflect.AnnotatedWildcardType")
                protected interface AnnotatedWildcardType {

                    /**
                     * Returns {@code true} if the supplied instance implements {@code java.lang.reflect.AnnotatedWildcardType}.
                     *
                     * @param value The annotated element to consider.
                     * @return {@code true} if the supplied instance is of type {@code java.lang.reflect.AnnotatedWildcardType}.
                     */
                    @JavaDispatcher.Instance
                    boolean isInstance(AnnotatedElement value);

                    /**
                     * Returns the supplied annotated element's annotated lower bounds.
                     *
                     * @param value The annotated element to resolve.
                     * @return An array of annotated lower bounds for the supplied annotated elements.
                     */
                    AnnotatedElement[] getAnnotatedLowerBounds(AnnotatedElement value);
                }
            }

            /**
             * A chained annotation reader for reading a type variable's type argument.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForTypeVariableBoundType extends Delegator.Chained {

                /**
                 * A dispatcher to interact with {@code java.lang.reflect.AnnotatedTypeVariable}.
                 */
                private static final AnnotatedTypeVariable ANNOTATED_TYPE_VARIABLE = doPrivileged(JavaDispatcher.of(AnnotatedTypeVariable.class));

                /**
                 * The type variable's index.
                 */
                private final int index;

                /**
                 * Creates a chained annotation reader for reading a type variable's bound type.
                 *
                 * @param annotationReader The annotation reader from which to delegate.
                 * @param index            The type variable's index.
                 */
                protected ForTypeVariableBoundType(AnnotationReader annotationReader, int index) {
                    super(annotationReader);
                    this.index = index;
                }

                @Override
                protected AnnotatedElement resolve(AnnotatedElement annotatedElement) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A proxy to interact with {@code java.lang.reflect.AnnotatedTypeVariable}.
                 */
                @JavaDispatcher.Proxied("java.lang.reflect.AnnotatedTypeVariable")
                protected interface AnnotatedTypeVariable {

                    /**
                     * Returns {@code true} if the supplied instance implements {@code java.lang.reflect.AnnotatedTypeVariable}.
                     *
                     * @param value The annotated element to consider.
                     * @return {@code true} if the supplied instance is of type {@code java.lang.reflect.AnnotatedTypeVariable}.
                     */
                    @JavaDispatcher.Instance
                    boolean isInstance(AnnotatedElement value);

                    /**
                     * Returns the supplied annotated type variable's annotated bounds.
                     *
                     * @param value The annotated type variable to resolve.
                     * @return An array of annotated upper bounds for the supplied annotated type variable.
                     */
                    AnnotatedElement[] getAnnotatedBounds(AnnotatedElement value);
                }

                /**
                 * A chained annotation reader for reading a formal type variable's type argument.
                 */
                @HashCodeAndEqualsPlugin.Enhance
                protected static class OfFormalTypeVariable extends Delegator {

                    /**
                     * A dispatcher to interact with {@code java.lang.reflect.TypeVariable}.
                     */
                    private static final FormalTypeVariable TYPE_VARIABLE = doPrivileged(JavaDispatcher.of(FormalTypeVariable.class));

                    /**
                     * The represented type variable.
                     */
                    private final TypeVariable<?> typeVariable;

                    /**
                     * The type variable's index.
                     */
                    private final int index;

                    /**
                     * Creates a chained annotation reader for reading a formal type variable's bound type.
                     *
                     * @param typeVariable The represented type variable.
                     * @param index        The type variable's index.
                     */
                    protected OfFormalTypeVariable(TypeVariable<?> typeVariable, int index) {
                        this.typeVariable = typeVariable;
                        this.index = index;
                    }

                    public AnnotatedElement resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    /**
                     * A proxy to interact with {@code java.lang.reflect.TypeVariable}.
                     */
                    @JavaDispatcher.Proxied("java.lang.reflect.TypeVariable")
                    protected interface FormalTypeVariable {

                        /**
                         * Returns the supplied annotated type variable's annotated bounds or an empty array if this
                         * feature is not supported.
                         *
                         * @param value The annotated type variable to resolve.
                         * @return An array of annotated upper bounds for the supplied annotated type variable or an
                         * empty array if this feature is not supported.
                         */
                        @JavaDispatcher.Defaults
                        AnnotatedElement[] getAnnotatedBounds(Object value);
                    }
                }
            }

            /**
             * A chained annotation reader for reading a parameterized type's type argument.
             */
            @HashCodeAndEqualsPlugin.Enhance
            class ForTypeArgument extends Delegator.Chained {

                /**
                 * A dispatcher to interact with {@code java.lang.reflect.AnnotatedParameterizedType}.
                 */
                private static final AnnotatedParameterizedType ANNOTATED_PARAMETERIZED_TYPE = doPrivileged(JavaDispatcher.of(AnnotatedParameterizedType.class));

                /**
                 * The type argument's index.
                 */
                private final int index;

                /**
                 * Creates a chained annotation reader for reading a component type.
                 *
                 * @param annotationReader The annotation reader from which to delegate.
                 * @param index            The type argument's index.
                 */
                protected ForTypeArgument(AnnotationReader annotationReader, int index) {
                    super(annotationReader);
                    this.index = index;
                }

                @Override
                protected AnnotatedElement resolve(AnnotatedElement annotatedElement) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A proxy to interact with {@code java.lang.reflect.AnnotatedParameterizedType}.
                 */
                @JavaDispatcher.Proxied("java.lang.reflect.AnnotatedParameterizedType")
                protected interface AnnotatedParameterizedType {

                    /**
                     * Returns {@code true} if the supplied instance implements {@code java.lang.reflect.AnnotatedParameterizedType}.
                     *
                     * @param value The annotated element to consider.
                     * @return {@code true} if the supplied instance is of type {@code java.lang.reflect.AnnotatedParameterizedType}.
                     */
                    @JavaDispatcher.Instance
                    boolean isInstance(AnnotatedElement value);

                    /**
                     * Returns the supplied annotated parameterize type's annotated actual type arguments.
                     *
                     * @param value The annotated type variable to resolve.
                     * @return The supplied annotated parameterize type's annotated actual type arguments.
                     */
                    AnnotatedElement[] getAnnotatedActualTypeArguments(AnnotatedElement value);
                }
            }

            /**
             * A chained annotation reader for reading a component type.
             */
            class ForComponentType extends Delegator.Chained {

                /**
                 * A dispatcher for interacting with {@code java.lang.reflect.AnnotatedArrayType}.
                 */
                private static final AnnotatedParameterizedType ANNOTATED_PARAMETERIZED_TYPE = doPrivileged(JavaDispatcher.of(AnnotatedParameterizedType.class));

                /**
                 * Creates a chained annotation reader for reading a component type.
                 *
                 * @param annotationReader The annotation reader from which to delegate.
                 */
                protected ForComponentType(AnnotationReader annotationReader) {
                    super(annotationReader);
                }

                @Override
                protected AnnotatedElement resolve(AnnotatedElement annotatedElement) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A proxy to interact with {@code java.lang.reflect.AnnotatedArrayType}.
                 */
                @JavaDispatcher.Proxied("java.lang.reflect.AnnotatedArrayType")
                protected interface AnnotatedParameterizedType {

                    /**
                     * Returns {@code true} if the supplied instance implements {@code java.lang.reflect.AnnotatedArrayType}.
                     *
                     * @param value The annotated element to consider.
                     * @return {@code true} if the supplied instance is of type {@code java.lang.reflect.AnnotatedArrayType}.
                     */
                    @JavaDispatcher.Instance
                    boolean isInstance(AnnotatedElement value);

                    /**
                     * Returns the supplied annotated array type's annotated component type.
                     *
                     * @param value The annotated array type to resolve.
                     * @return The supplied annotated array type's annotated component type.
                     */
                    AnnotatedElement getAnnotatedGenericComponentType(AnnotatedElement value);
                }
            }

            /**
             * A chained annotation reader for reading an owner type.
             */
            class ForOwnerType extends Delegator.Chained {

                /**
                 * A dispatcher for interacting with {@code java.lang.reflect.AnnotatedType}.
                 */
                private static final AnnotatedType ANNOTATED_TYPE = doPrivileged(JavaDispatcher.of(AnnotatedType.class));

                /**
                 * Creates a chained annotation reader for reading an owner type if it is accessible.
                 *
                 * @param annotationReader The annotation reader from which to delegate.
                 */
                protected ForOwnerType(AnnotationReader annotationReader) {
                    super(annotationReader);
                }

                @Override
                protected AnnotatedElement resolve(AnnotatedElement annotatedElement) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A proxy to interact with {@code java.lang.reflect.AnnotatedType}.
                 */
                @JavaDispatcher.Proxied("java.lang.reflect.AnnotatedType")
                protected interface AnnotatedType {

                    /**
                     * Returns the type's annotated owner type or {@code null} if this feature is not supported.
                     *
                     * @param value The annotated type to resolve.
                     * @return The annotated owner type for the supplied annotated type or {@code null} if this feature is not supported.
                     */
                    @MaybeNull
                    @JavaDispatcher.Defaults
                    AnnotatedElement getAnnotatedOwnerType(AnnotatedElement value);
                }
            }
        }

        /**
         * An abstract base implementation of a generic type description.
         */
        abstract class AbstractBase extends ModifierReviewable.AbstractBase implements Generic {

            public int getModifiers() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asGenericType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asRawType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(java.lang.reflect.Type type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A lazy proxy for representing a {@link Generic} for a loaded type. This proxy is used to
         * avoid locks when Byte Buddy is loaded circularly.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class LazyProxy implements InvocationHandler {

            /**
             * The represented loaded type.
             */
            private final Class<?> type;

            /**
             * Creates a new lazy proxy.
             *
             * @param type The represented loaded type.
             */
            protected LazyProxy(Class<?> type) {
                this.type = type;
            }

            protected static Generic of(Class<?> type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Object invoke(Object proxy, Method method, @MaybeNull Object[] argument) throws Throwable {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * <p>
         * A raw type representation of a non-generic type. This raw type differs from a raw type in the Java programming language by
         * representing a minimal erasure compared to Java's full erasure. This means that generic types are preserved as long as they
         * do not involve a type variable. Nested type variables are erased on the deepest possible level.
         * </p>
         * <p>
         * All fields, methods, interfaces and the super type that are returned from this instance represent appropriately erased types.
         * </p>
         */
        abstract class OfNonGenericType extends AbstractBase {

            public Sort getSort() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic getSuperClass() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getInterfaces() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RecordComponentList<RecordComponentDescription.InGenericShape> getRecordComponents() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getTypeArguments() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic findBindingOf(Generic typeVariable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public <T> T accept(Visitor<T> visitor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getTypeName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getUpperBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getLowerBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeVariableSource getTypeVariableSource() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getSymbol() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackSize getStackSize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getActualName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isArray() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isPrimitive() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRecord() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(java.lang.reflect.Type type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Iterator<TypeDefinition> iterator() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @CachedReturnPlugin.Enhance("hashCode")
            public int hashCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @SuppressFBWarnings(value = "EQ_CHECK_FOR_OPERAND_NOT_COMPATIBLE_WITH_THIS", justification = "Type check is performed by erasure implementation.")
            public boolean equals(@MaybeNull Object other) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Represents a non-generic type for a loaded {@link Class}.
             */
            public static class ForLoadedType extends OfNonGenericType {

                /**
                 * A cache of generic type descriptions for commonly used types to avoid unnecessary allocations.
                 */
                private static final Map<Class<?>, Generic> TYPE_CACHE;

                /*
                 * Initializes the type cache.
                 */
                static {
                    TYPE_CACHE = new HashMap<Class<?>, Generic>();
                    TYPE_CACHE.put(TargetType.class, new ForLoadedType(TargetType.class));
                    TYPE_CACHE.put(Class.class, new ForLoadedType(Class.class));
                    TYPE_CACHE.put(Throwable.class, new ForLoadedType(Throwable.class));
                    TYPE_CACHE.put(Annotation.class, new ForLoadedType(Annotation.class));
                    TYPE_CACHE.put(Object.class, new ForLoadedType(Object.class));
                    TYPE_CACHE.put(String.class, new ForLoadedType(String.class));
                    TYPE_CACHE.put(Boolean.class, new ForLoadedType(Boolean.class));
                    TYPE_CACHE.put(Byte.class, new ForLoadedType(Byte.class));
                    TYPE_CACHE.put(Short.class, new ForLoadedType(Short.class));
                    TYPE_CACHE.put(Character.class, new ForLoadedType(Character.class));
                    TYPE_CACHE.put(Integer.class, new ForLoadedType(Integer.class));
                    TYPE_CACHE.put(Long.class, new ForLoadedType(Long.class));
                    TYPE_CACHE.put(Float.class, new ForLoadedType(Float.class));
                    TYPE_CACHE.put(Double.class, new ForLoadedType(Double.class));
                    TYPE_CACHE.put(void.class, new ForLoadedType(void.class));
                    TYPE_CACHE.put(boolean.class, new ForLoadedType(boolean.class));
                    TYPE_CACHE.put(byte.class, new ForLoadedType(byte.class));
                    TYPE_CACHE.put(short.class, new ForLoadedType(short.class));
                    TYPE_CACHE.put(char.class, new ForLoadedType(char.class));
                    TYPE_CACHE.put(int.class, new ForLoadedType(int.class));
                    TYPE_CACHE.put(long.class, new ForLoadedType(long.class));
                    TYPE_CACHE.put(float.class, new ForLoadedType(float.class));
                    TYPE_CACHE.put(double.class, new ForLoadedType(double.class));
                }

                /**
                 * The type that this instance represents.
                 */
                private final Class<?> type;

                /**
                 * The annotation reader to query for the non-generic type's annotations.
                 */
                private final AnnotationReader annotationReader;

                /**
                 * Creates a new description of a generic type of a loaded type. This constructor should not normally be used.
                 * Use {@link ForLoadedType#of(Class)} instead.
                 *
                 * @param type The represented type.
                 */
                public ForLoadedType(Class<?> type) {
                    this(type, AnnotationReader.NoOp.INSTANCE);
                }

                /**
                 * /**
                 * Creates a new description of a generic type of a loaded type.
                 *
                 * @param type             The represented type.
                 * @param annotationReader The annotation reader to query for the non-generic type's annotations.
                 */
                protected ForLoadedType(Class<?> type, AnnotationReader annotationReader) {
                    this.type = type;
                    this.annotationReader = annotationReader;
                }

                public static Generic of(Class<?> type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean represents(java.lang.reflect.Type type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A type description for a type erasure. Compared to a {@link Latent} representation, this
             * representation does not allow for the specification of any complex properties but does
             * not require any form of navigation on the type.
             */
            public static class ForErasure extends OfNonGenericType {

                /**
                 * The represented type erasure.
                 */
                private final TypeDescription typeDescription;

                /**
                 * Creates a new description of a non-generic type as an erasure.
                 *
                 * @param typeDescription The represented type erasure.
                 */
                public ForErasure(TypeDescription typeDescription) {
                    this.typeDescription = typeDescription;
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A latent description of a non-generic type.
             */
            public static class Latent extends OfNonGenericType {

                /**
                 * The non-generic type's raw type.
                 */
                private final TypeDescription typeDescription;

                /**
                 * The non-generic type's declaring type.
                 */
                @MaybeNull
                private final TypeDescription.Generic declaringType;

                /**
                 * The annotation source to query for the declared annotations.
                 */
                private final AnnotationSource annotationSource;

                /**
                 * Creates a non-generic type with an implicit owner type.
                 *
                 * @param typeDescription  The non-generic type's raw type.
                 * @param annotationSource The annotation source to query for the declared annotations.
                 */
                public Latent(TypeDescription typeDescription, AnnotationSource annotationSource) {
                    this(typeDescription, typeDescription.getDeclaringType(), annotationSource);
                }

                /**
                 * Creates a non-generic type with a raw owner type.
                 *
                 * @param typeDescription  The non-generic type's raw type.
                 * @param declaringType    The non-generic type's declaring type.
                 * @param annotationSource The annotation source to query for the declared annotations.
                 */
                private Latent(TypeDescription typeDescription, @MaybeNull TypeDescription declaringType, AnnotationSource annotationSource) {
                    this(typeDescription, declaringType == null ? Generic.UNDEFINED : declaringType.asGenericType(), annotationSource);
                }

                /**
                 * Creates a non-generic type.
                 *
                 * @param typeDescription  The non-generic type's raw type.
                 * @param declaringType    The non-generic type's declaring type.
                 * @param annotationSource The annotation source to query for the declared annotations.
                 */
                protected Latent(TypeDescription typeDescription, @MaybeNull Generic declaringType, AnnotationSource annotationSource) {
                    this.typeDescription = typeDescription;
                    this.declaringType = declaringType;
                    this.annotationSource = annotationSource;
                }

                @MaybeNull
                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A representation of a raw type that preserves its generic super types' generic information with a minimum
             * but erases all of their members' types.
             */
            public static class ForReifiedErasure extends OfNonGenericType {

                /**
                 * The represented type erasure.
                 */
                private final TypeDescription typeDescription;

                /**
                 * Creates a new reified non-generic type.
                 *
                 * @param typeDescription The represented type erasure.
                 */
                protected ForReifiedErasure(TypeDescription typeDescription) {
                    this.typeDescription = typeDescription;
                }

                protected static Generic of(TypeDescription typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getSuperClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getInterfaces() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A base implementation of a generic type description that represents a potentially generic array. Instances represent a non-generic type
         * if the given component type is non-generic.
         */
        abstract class OfGenericArray extends AbstractBase {

            @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
            public Sort getSort() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
            public TypeDescription asErasure() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic getSuperClass() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getInterfaces() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RecordComponentList<RecordComponentDescription.InGenericShape> getRecordComponents() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getUpperBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getLowerBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeVariableSource getTypeVariableSource() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getTypeArguments() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic findBindingOf(Generic typeVariable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic getOwnerType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getSymbol() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getTypeName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getActualName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isArray() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isPrimitive() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRecord() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Iterator<TypeDefinition> iterator() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public <T> T accept(Visitor<T> visitor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackSize getStackSize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @CachedReturnPlugin.Enhance("hashCode")
            @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
            public int hashCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @SuppressFBWarnings(value = { "EQ_CHECK_FOR_OPERAND_NOT_COMPATIBLE_WITH_THIS", "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE" }, justification = "Type check is performed by erasure implementation. Assuming component type for array type.")
            public boolean equals(@MaybeNull Object other) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A description of a loaded generic array type.
             */
            public static class ForLoadedType extends OfGenericArray {

                /**
                 * The loaded generic array type.
                 */
                private final GenericArrayType genericArrayType;

                /**
                 * The annotation reader to query for the generic array type's annotations.
                 */
                private final AnnotationReader annotationReader;

                /**
                 * Creates a type description of the given generic array type.
                 *
                 * @param genericArrayType The loaded generic array type.
                 */
                public ForLoadedType(GenericArrayType genericArrayType) {
                    this(genericArrayType, AnnotationReader.NoOp.INSTANCE);
                }

                /**
                 * Creates a type description of the given generic array type.
                 *
                 * @param genericArrayType The loaded generic array type.
                 * @param annotationReader The annotation reader to query for the generic array type's annotations.
                 */
                protected ForLoadedType(GenericArrayType genericArrayType, AnnotationReader annotationReader) {
                    this.genericArrayType = genericArrayType;
                    this.annotationReader = annotationReader;
                }

                @MaybeNull
                public Generic getComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean represents(java.lang.reflect.Type type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A latent implementation of a generic array type.
             */
            public static class Latent extends OfGenericArray {

                /**
                 * The component type of the generic array.
                 */
                private final Generic componentType;

                /**
                 * The annotation source to query for the declared annotations.
                 */
                private final AnnotationSource annotationSource;

                /**
                 * Creates a latent representation of a generic array type.
                 *
                 * @param componentType    The component type.
                 * @param annotationSource The annotation source to query for the declared annotations.
                 */
                public Latent(Generic componentType, AnnotationSource annotationSource) {
                    this.componentType = componentType;
                    this.annotationSource = annotationSource;
                }

                public Generic getComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A base implementation of a generic type description that represents a wildcard type.
         */
        abstract class OfWildcardType extends AbstractBase {

            /**
             * The source code representation of a wildcard.
             */
            public static final String SYMBOL = "?";

            public Sort getSort() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription asErasure() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic getSuperClass() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getInterfaces() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RecordComponentList<RecordComponentDescription.InGenericShape> getRecordComponents() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic getComponentType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeVariableSource getTypeVariableSource() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getTypeArguments() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic findBindingOf(Generic typeVariable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic getOwnerType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getSymbol() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getTypeName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getActualName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isPrimitive() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isArray() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRecord() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(java.lang.reflect.Type type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Iterator<TypeDefinition> iterator() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public <T> T accept(Visitor<T> visitor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackSize getStackSize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @CachedReturnPlugin.Enhance("hashCode")
            public int hashCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public boolean equals(@MaybeNull Object other) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Description of a loaded wildcard.
             */
            public static class ForLoadedType extends OfWildcardType {

                /**
                 * The represented loaded wildcard type.
                 */
                private final WildcardType wildcardType;

                /**
                 * The annotation reader to query for the wildcard type's annotations.
                 */
                private final AnnotationReader annotationReader;

                /**
                 * Creates a description of a loaded wildcard.
                 *
                 * @param wildcardType The represented loaded wildcard type.
                 */
                public ForLoadedType(WildcardType wildcardType) {
                    this(wildcardType, AnnotationReader.NoOp.INSTANCE);
                }

                /**
                 * Creates a description of a loaded wildcard.
                 *
                 * @param wildcardType     The represented loaded wildcard type.
                 * @param annotationReader The annotation reader to query for the wildcard type's annotations.
                 */
                protected ForLoadedType(WildcardType wildcardType, AnnotationReader annotationReader) {
                    this.wildcardType = wildcardType;
                    this.annotationReader = annotationReader;
                }

                public TypeList.Generic getUpperBounds() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getLowerBounds() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean represents(java.lang.reflect.Type type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A type list representing an upper-bound type variable's bound types.
                 */
                protected static class WildcardUpperBoundTypeList extends TypeList.Generic.AbstractBase {

                    /**
                     * The represented upper bounds.
                     */
                    private final java.lang.reflect.Type[] upperBound;

                    /**
                     * The annotation reader to query for type annotations.
                     */
                    private final AnnotationReader annotationReader;

                    /**
                     * Creates a type list for a wildcard type's upper bounds.
                     *
                     * @param upperBound       The represented upper bounds.
                     * @param annotationReader The annotation reader to query for type annotations.
                     */
                    protected WildcardUpperBoundTypeList(java.lang.reflect.Type[] upperBound, AnnotationReader annotationReader) {
                        this.upperBound = upperBound;
                        this.annotationReader = annotationReader;
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A type list representing an upper-bound type variable's bound types.
                 */
                protected static class WildcardLowerBoundTypeList extends TypeList.Generic.AbstractBase {

                    /**
                     * The represented lower bounds.
                     */
                    private final java.lang.reflect.Type[] lowerBound;

                    /**
                     * The annotation reader to query for type annotations.
                     */
                    private final AnnotationReader annotationReader;

                    /**
                     * Creates a type list for a wildcard type's lower bounds.
                     *
                     * @param lowerBound       The represented lower bounds.
                     * @param annotationReader The annotation reader to query for type annotations.
                     */
                    protected WildcardLowerBoundTypeList(java.lang.reflect.Type[] lowerBound, AnnotationReader annotationReader) {
                        this.lowerBound = lowerBound;
                        this.annotationReader = annotationReader;
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A latent description of a wildcard type.
             */
            public static class Latent extends OfWildcardType {

                /**
                 * The wildcard's upper bounds.
                 */
                private final List<? extends Generic> upperBounds;

                /**
                 * The wildcard's lower bounds.
                 */
                private final List<? extends Generic> lowerBounds;

                /**
                 * The annotation source to query for the declared annotations.
                 */
                private final AnnotationSource annotationSource;

                /**
                 * Creates a description of a latent wildcard.
                 *
                 * @param upperBounds      The wildcard's upper bounds.
                 * @param lowerBounds      The wildcard's lower bounds.
                 * @param annotationSource The annotation source to query for the declared annotations.
                 */
                protected Latent(List<? extends Generic> upperBounds, List<? extends Generic> lowerBounds, AnnotationSource annotationSource) {
                    this.upperBounds = upperBounds;
                    this.lowerBounds = lowerBounds;
                    this.annotationSource = annotationSource;
                }

                public static Generic unbounded(AnnotationSource annotationSource) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static Generic boundedAbove(Generic upperBound, AnnotationSource annotationSource) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public static Generic boundedBelow(Generic lowerBound, AnnotationSource annotationSource) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getUpperBounds() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getLowerBounds() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A base implementation of a generic type description that represents a parameterized type.
         */
        abstract class OfParameterizedType extends AbstractBase {

            public Sort getSort() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic getSuperClass() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getInterfaces() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RecordComponentList<RecordComponentDescription.InGenericShape> getRecordComponents() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic findBindingOf(Generic typeVariable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getUpperBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getLowerBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic getComponentType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeVariableSource getTypeVariableSource() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getSymbol() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getTypeName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getActualName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isPrimitive() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isArray() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRecord() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(java.lang.reflect.Type type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Iterator<TypeDefinition> iterator() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public <T> T accept(Visitor<T> visitor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackSize getStackSize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @CachedReturnPlugin.Enhance("hashCode")
            public int hashCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public boolean equals(@MaybeNull Object other) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A rendering delegate for resolving a parameterized type's {@link Object#toString()} representation.
             */
            protected enum RenderingDelegate {

                /**
                 * A rendering delegate for any VM prior to Java 9 where types are concatenated using a {@code .} character
                 * and where the fully qualified names are appended to non-parameterized types.
                 */
                FOR_LEGACY_VM {

                    @Override
                    protected void apply(StringBuilder stringBuilder, TypeDescription erasure, @MaybeNull Generic ownerType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ,
                /**
                 * A rendering delegate for any VM supporting Java 8 or newer where a type's simple name is appended.
                 */
                FOR_JAVA_8_CAPABLE_VM {

                    @Override
                    protected void apply(StringBuilder stringBuilder, TypeDescription erasure, @MaybeNull Generic ownerType) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
                ;

                /**
                 * A rendering delegate for the current VM.
                 */
                protected static final RenderingDelegate CURRENT = ClassFileVersion.ofThisVm(ClassFileVersion.JAVA_V5).isAtLeast(ClassFileVersion.JAVA_V8) ? RenderingDelegate.FOR_JAVA_8_CAPABLE_VM : RenderingDelegate.FOR_LEGACY_VM;

                /**
                 * Applies this rendering delegate.
                 *
                 * @param stringBuilder The string builder which is used for creating a parameterized type's string representation.
                 * @param erasure       The rendered type's erasure.
                 * @param ownerType     The rendered type's owner type which might be {@code null}.
                 */
                protected abstract void apply(StringBuilder stringBuilder, TypeDescription erasure, @MaybeNull Generic ownerType);
            }

            /**
             * Description of a loaded parameterized type.
             */
            public static class ForLoadedType extends OfParameterizedType {

                /**
                 * The represented parameterized type.
                 */
                private final ParameterizedType parameterizedType;

                /**
                 * The annotation reader to query for the parameterized type's annotations.
                 */
                private final AnnotationReader annotationReader;

                /**
                 * Creates a description of the loaded parameterized type.
                 *
                 * @param parameterizedType The represented parameterized type.
                 */
                public ForLoadedType(ParameterizedType parameterizedType) {
                    this(parameterizedType, AnnotationReader.NoOp.INSTANCE);
                }

                /**
                 * Creates a description of the loaded parameterized type.
                 *
                 * @param parameterizedType The represented parameterized type.
                 * @param annotationReader  The annotation reader to query for the parameterized type's annotations.
                 */
                protected ForLoadedType(ParameterizedType parameterizedType, AnnotationReader annotationReader) {
                    this.parameterizedType = parameterizedType;
                    this.annotationReader = annotationReader;
                }

                public TypeList.Generic getTypeArguments() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean represents(java.lang.reflect.Type type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A type list that represents a loaded parameterized type's parameter types.
                 */
                protected static class ParameterArgumentTypeList extends TypeList.Generic.AbstractBase {

                    /**
                     * The represented argument types.
                     */
                    private final java.lang.reflect.Type[] argumentType;

                    /**
                     * The annotation reader to query for type annotations.
                     */
                    private final AnnotationReader annotationReader;

                    /**
                     * Creates a list representing a parameterized type's type arguments.
                     *
                     * @param argumentType     The represented argument types.
                     * @param annotationReader The annotation reader to query for type annotations.
                     */
                    protected ParameterArgumentTypeList(java.lang.reflect.Type[] argumentType, AnnotationReader annotationReader) {
                        this.argumentType = argumentType;
                        this.annotationReader = annotationReader;
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A latent description of a parameterized type.
             */
            public static class Latent extends OfParameterizedType {

                /**
                 * The raw type of the described parameterized type.
                 */
                private final TypeDescription rawType;

                /**
                 * This parameterized type's owner type or {@code null} if no owner type exists.
                 */
                @MaybeNull
                private final Generic ownerType;

                /**
                 * The parameters of this parameterized type.
                 */
                private final List<? extends Generic> parameters;

                /**
                 * The annotation source to query for the declared annotations.
                 */
                private final AnnotationSource annotationSource;

                /**
                 * Creates a description of a latent parameterized type.
                 *
                 * @param rawType          The raw type of the described parameterized type.
                 * @param ownerType        This parameterized type's owner type or {@code null} if no owner type exists.
                 * @param parameters       The parameters of this parameterized type.
                 * @param annotationSource The annotation source to query for the declared annotations.
                 */
                public Latent(TypeDescription rawType, @MaybeNull Generic ownerType, List<? extends Generic> parameters, AnnotationSource annotationSource) {
                    this.rawType = rawType;
                    this.ownerType = ownerType;
                    this.parameters = parameters;
                    this.annotationSource = annotationSource;
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getTypeArguments() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A representation of a parameterized type that is a super type of a raw type but preserves the minimal type information
             * that is required for allowing creating correct erasures for overridden methods. All members' types are erased and all
             * type arguments are reduced to their erasure.
             */
            public static class ForReifiedType extends OfParameterizedType {

                /**
                 * The represented parameterized type.
                 */
                private final Generic parameterizedType;

                /**
                 * Creates a new reified parameterized type.
                 *
                 * @param parameterizedType The represented parameterized type.
                 */
                protected ForReifiedType(Generic parameterizedType) {
                    this.parameterizedType = parameterizedType;
                }

                @MaybeNull
                public Generic getSuperClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getInterfaces() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getTypeArguments() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * Represents an erasure as a generic type where all type variables are representing their own arguments.
             */
            public static class ForGenerifiedErasure extends OfParameterizedType {

                /**
                 * The represented erasure.
                 */
                private final TypeDescription typeDescription;

                /**
                 * Creates a new generified erasure.
                 *
                 * @param typeDescription The represented erasure.
                 */
                protected ForGenerifiedErasure(TypeDescription typeDescription) {
                    this.typeDescription = typeDescription;
                }

                public static Generic of(TypeDescription typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getTypeArguments() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A base implementation of a generic type description that represents a type variable.
         */
        abstract class OfTypeVariable extends AbstractBase {

            public Sort getSort() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeDescription asErasure() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic getSuperClass() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getInterfaces() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RecordComponentList<RecordComponentDescription.InGenericShape> getRecordComponents() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic getComponentType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getTypeArguments() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic findBindingOf(Generic typeVariable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getLowerBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic getOwnerType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getTypeName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getActualName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public <T> T accept(Visitor<T> visitor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackSize getStackSize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isArray() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isPrimitive() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRecord() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(java.lang.reflect.Type type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Iterator<TypeDefinition> iterator() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @CachedReturnPlugin.Enhance("hashCode")
            public int hashCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public boolean equals(@MaybeNull Object other) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Implementation of a symbolic type variable.
             */
            public static class Symbolic extends Generic.AbstractBase {

                /**
                 * The symbol of the symbolic type variable.
                 */
                private final String symbol;

                /**
                 * The annotation source to query for the declared annotations.
                 */
                private final AnnotationSource annotationSource;

                /**
                 * Creates a symbolic type variable.
                 *
                 * @param symbol           The symbol of the symbolic type variable.
                 * @param annotationSource The annotation source to query for the declared annotations.
                 */
                public Symbolic(String symbol, AnnotationSource annotationSource) {
                    this.symbol = symbol;
                    this.annotationSource = annotationSource;
                }

                public Sort getSort() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getSymbol() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getUpperBounds() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeVariableSource getTypeVariableSource() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @MaybeNull
                public Generic getSuperClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getInterfaces() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public RecordComponentList<RecordComponentDescription.InGenericShape> getRecordComponents() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic getComponentType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getTypeArguments() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic findBindingOf(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getLowerBounds() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Generic getOwnerType() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getTypeName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getActualName() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public <T> T accept(Visitor<T> visitor) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public StackSize getStackSize() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean isArray() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean isPrimitive() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean isRecord() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean represents(java.lang.reflect.Type type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterator<TypeDefinition> iterator() {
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

                @Override
                public String toString() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * Description of a loaded type variable.
             */
            public static class ForLoadedType extends OfTypeVariable {

                /**
                 * The represented type variable.
                 */
                private final TypeVariable<?> typeVariable;

                /**
                 * The annotation reader to query for the variable's annotations.
                 */
                private final AnnotationReader annotationReader;

                /**
                 * Creates a description of a loaded type variable.
                 *
                 * @param typeVariable The represented type variable.
                 */
                public ForLoadedType(TypeVariable<?> typeVariable) {
                    this(typeVariable, AnnotationReader.NoOp.INSTANCE);
                }

                /**
                 * Creates a description of a loaded type variable with an annotation.
                 *
                 * @param typeVariable     The represented type variable.
                 * @param annotationReader The annotation reader to query for the variable's annotations.
                 */
                protected ForLoadedType(TypeVariable<?> typeVariable, AnnotationReader annotationReader) {
                    this.typeVariable = typeVariable;
                    this.annotationReader = annotationReader;
                }

                public TypeVariableSource getTypeVariableSource() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getUpperBounds() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getSymbol() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public boolean represents(java.lang.reflect.Type type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A list of type variable bounds for a loaded {@link TypeVariable} that resolves annotations..
                 */
                protected static class TypeVariableBoundList extends TypeList.Generic.AbstractBase {

                    /**
                     * The type variable bounds.
                     */
                    private final java.lang.reflect.Type[] bound;

                    /**
                     * The annotation reader to query for the type bounds.
                     */
                    private final AnnotationReader annotationReader;

                    /**
                     * Creates a new list for a {@link TypeVariable}'s bound.
                     *
                     * @param bound            The type variable bounds.
                     * @param annotationReader The annotation reader to query for the type bounds.
                     */
                    protected TypeVariableBoundList(java.lang.reflect.Type[] bound, AnnotationReader annotationReader) {
                        this.bound = bound;
                        this.annotationReader = annotationReader;
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A type variable with explicit annotations that replace the annotations that are declared by the provided type variable.
             */
            public static class WithAnnotationOverlay extends OfTypeVariable {

                /**
                 * The type variable to represent.
                 */
                private final Generic typeVariable;

                /**
                 * The annotation source to query for the declared annotations.
                 */
                private final AnnotationSource annotationSource;

                /**
                 * Creates a new type definition for a type variable with explicit annotations.
                 *
                 * @param typeVariable     The type variable to represent.
                 * @param annotationSource The annotation source to query for the declared annotations.
                 */
                public WithAnnotationOverlay(Generic typeVariable, AnnotationSource annotationSource) {
                    this.typeVariable = typeVariable;
                    this.annotationSource = annotationSource;
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getUpperBounds() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeVariableSource getTypeVariableSource() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public String getSymbol() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A lazy projection of a generic type. Such projections allow to only read generic type information in case it is required. This
         * is meaningful as the Java virtual needs to process generic type information which requires extra resources. Also, this allows
         * the extraction of non-generic type information even if the generic type information is invalid.
         */
        abstract class LazyProjection extends AbstractBase {

            /**
             * Resolves the actual generic type.
             *
             * @return An actual description of the represented generic type.
             */
            protected abstract Generic resolve();

            public Sort getSort() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public FieldList<FieldDescription.InGenericShape> getDeclaredFields() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public MethodList<MethodDescription.InGenericShape> getDeclaredMethods() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public RecordComponentList<RecordComponentDescription.InGenericShape> getRecordComponents() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getUpperBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getLowerBounds() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic getComponentType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeList.Generic getTypeArguments() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic findBindingOf(Generic typeVariable) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public TypeVariableSource getTypeVariableSource() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public Generic getOwnerType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getTypeName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getSymbol() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getActualName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public <T> T accept(Visitor<T> visitor) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackSize getStackSize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isArray() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isPrimitive() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isRecord() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean represents(java.lang.reflect.Type type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            @CachedReturnPlugin.Enhance("hashCode")
            public int hashCode() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public boolean equals(@MaybeNull Object other) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            public String toString() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * A lazy projection of a type with a lazy resolution of super class and interface types. A lazy navigation
             * must only be used for describing types that are guaranteed to define a super class and interface types,
             * i.e. non-generic types and parameterized types. Lazy navigation can also be applied to array types where
             * the usage does however make little sense as those properties are never generic.
             */
            public abstract static class WithLazyNavigation extends LazyProjection {

                @MaybeNull
                public Generic getSuperClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getInterfaces() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterator<TypeDefinition> iterator() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A lazy super class description for a lazy projection.
                 */
                protected static class LazySuperClass extends WithLazyNavigation {

                    /**
                     * The lazy projection for which this description is a delegate.
                     */
                    private final LazyProjection delegate;

                    /**
                     * Creates a new lazy super class description.
                     *
                     * @param delegate The lazy projection for which this description is a delegate.
                     */
                    protected LazySuperClass(LazyProjection delegate) {
                        this.delegate = delegate;
                    }

                    @MaybeNull
                    protected static Generic of(LazyProjection delegate) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming super class for given instance.")
                    public TypeDescription asErasure() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @CachedReturnPlugin.Enhance("resolved")
                    @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming super class for given instance.")
                    protected Generic resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy interface type description for a lazy projection.
                 */
                protected static class LazyInterfaceType extends WithLazyNavigation {

                    /**
                     * The lazy projection for which this description is a delegate.
                     */
                    private final LazyProjection delegate;

                    /**
                     * The index of the interface in question.
                     */
                    private final int index;

                    /**
                     * The raw interface that is declared by the erasure of the represented lazy projection.
                     */
                    private final TypeDescription.Generic rawInterface;

                    /**
                     * Creates a new lazy interface type.
                     *
                     * @param delegate     The lazy projection for which this description is a delegate.
                     * @param index        The index of the interface in question.
                     * @param rawInterface The raw interface that is declared by the erasure of the represented lazy projection.
                     */
                    protected LazyInterfaceType(LazyProjection delegate, int index, Generic rawInterface) {
                        this.delegate = delegate;
                        this.index = index;
                        this.rawInterface = rawInterface;
                    }

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public TypeDescription asErasure() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    @Override
                    @CachedReturnPlugin.Enhance("resolved")
                    protected Generic resolve() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A lazy representation of a lazy projection's interfaces.
                 */
                protected static class LazyInterfaceList extends TypeList.Generic.AbstractBase {

                    /**
                     * The lazy projection for which this description is a delegate.
                     */
                    private final LazyProjection delegate;

                    /**
                     * A list of raw interface types declared by the lazy projection's erasure.
                     */
                    private final TypeList.Generic rawInterfaces;

                    /**
                     * Creates a new lazy interface list.
                     *
                     * @param delegate      The lazy projection for which this description is a delegate.
                     * @param rawInterfaces A list of raw interface types declared by the lazy projection's erasure.
                     */
                    protected LazyInterfaceList(LazyProjection delegate, TypeList.Generic rawInterfaces) {
                        this.delegate = delegate;
                        this.rawInterfaces = rawInterfaces;
                    }

                    protected static TypeList.Generic of(LazyProjection delegate) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public Generic get(int index) {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }

                    public int size() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }

                /**
                 * A description of an annotated lazy type with lazy navigation.
                 */
                protected abstract static class OfAnnotatedElement extends WithLazyNavigation {

                    /**
                     * Returns the current type's annotation reader.
                     *
                     * @return The current type's annotation reader.
                     */
                    protected abstract AnnotationReader getAnnotationReader();

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A lazy projection of a type that resolves super class and interface types eagerly.
             */
            public abstract static class WithEagerNavigation extends LazyProjection {

                @MaybeNull
                public Generic getSuperClass() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeList.Generic getInterfaces() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Iterator<TypeDefinition> iterator() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                /**
                 * A description of an annotated lazy type with eager navigation.
                 */
                protected abstract static class OfAnnotatedElement extends WithEagerNavigation {

                    /**
                     * Returns the current type's annotation reader.
                     *
                     * @return The current type's annotation reader.
                     */
                    protected abstract AnnotationReader getAnnotationReader();

                    public AnnotationList getDeclaredAnnotations() {
                        throw new UnsupportedOperationException("STUB: not implemented");
                    }
                }
            }

            /**
             * A lazy projection of a generic super type.
             */
            public static class ForLoadedSuperClass extends LazyProjection.WithLazyNavigation.OfAnnotatedElement {

                /**
                 * The type of which the super class is represented.
                 */
                private final Class<?> type;

                /**
                 * Creates a new lazy projection of a type's super class.
                 *
                 * @param type The type of which the super class is represented.
                 */
                protected ForLoadedSuperClass(Class<?> type) {
                    this.type = type;
                }

                @MaybeNull
                public static Generic of(Class<?> type) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @CachedReturnPlugin.Enhance("resolved")
                protected Generic resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected AnnotationReader getAnnotationReader() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy projection of a field's type.
             */
            public static class ForLoadedFieldType extends LazyProjection.WithEagerNavigation.OfAnnotatedElement {

                /**
                 * The field of which the type is represented.
                 */
                private final Field field;

                /**
                 * Create's a lazy projection of a field type.
                 *
                 * @param field The field of which the type is represented.
                 */
                public ForLoadedFieldType(Field field) {
                    this.field = field;
                }

                @Override
                @CachedReturnPlugin.Enhance("resolved")
                protected Generic resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected AnnotationReader getAnnotationReader() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy projection of a method's generic return type.
             */
            public static class ForLoadedReturnType extends LazyProjection.WithEagerNavigation.OfAnnotatedElement {

                /**
                 * The method which defines the return type.
                 */
                private final Method method;

                /**
                 * Creates a new lazy projection of a method's return type.
                 *
                 * @param method The method which defines the return type.
                 */
                public ForLoadedReturnType(Method method) {
                    this.method = method;
                }

                @Override
                @CachedReturnPlugin.Enhance("resolved")
                protected Generic resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected AnnotationReader getAnnotationReader() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy projection of the parameter type of a {@link Constructor}.
             */
            public static class OfConstructorParameter extends LazyProjection.WithEagerNavigation.OfAnnotatedElement {

                /**
                 * The constructor of which a parameter type is represented.
                 */
                private final Constructor<?> constructor;

                /**
                 * The parameter's index.
                 */
                private final int index;

                /**
                 * The erasure of the parameter type.
                 */
                private final Class<?>[] erasure;

                /**
                 * Creates a lazy projection of a constructor's parameter.
                 *
                 * @param constructor The constructor of which a parameter type is represented.
                 * @param index       The parameter's index.
                 * @param erasure     The erasure of the parameter type.
                 */
                @SuppressFBWarnings(value = "EI_EXPOSE_REP2", justification = "The array is not modified by class contract.")
                public OfConstructorParameter(Constructor<?> constructor, int index, Class<?>[] erasure) {
                    this.constructor = constructor;
                    this.index = index;
                    this.erasure = erasure;
                }

                @Override
                @CachedReturnPlugin.Enhance("delegate")
                protected Generic resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected AnnotationReader getAnnotationReader() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy projection of the parameter type of a {@link Method}.
             */
            public static class OfMethodParameter extends LazyProjection.WithEagerNavigation.OfAnnotatedElement {

                /**
                 * The method of which a parameter type is represented.
                 */
                private final Method method;

                /**
                 * The parameter's index.
                 */
                private final int index;

                /**
                 * The erasures of the method's parameter types.
                 */
                private final Class<?>[] erasure;

                /**
                 * Creates a lazy projection of a constructor's parameter.
                 *
                 * @param method  The method of which a parameter type is represented.
                 * @param index   The parameter's index.
                 * @param erasure The erasures of the method's parameter types.
                 */
                @SuppressFBWarnings(value = "EI_EXPOSE_REP2", justification = "The array is not modified by class contract.")
                public OfMethodParameter(Method method, int index, Class<?>[] erasure) {
                    this.method = method;
                    this.index = index;
                    this.erasure = erasure;
                }

                @Override
                @CachedReturnPlugin.Enhance("resolved")
                protected Generic resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected AnnotationReader getAnnotationReader() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy projection of a {@code java.lang.reflect.RecordComponent}'s type.
             */
            public static class OfRecordComponent extends LazyProjection.WithEagerNavigation.OfAnnotatedElement {

                /**
                 * The represented record component.
                 */
                private final Object recordComponent;

                /**
                 * Creates a lazy projection of a {@code java.lang.reflect.RecordComponent}'s type.
                 *
                 * @param recordComponent The represented record component.
                 */
                protected OfRecordComponent(Object recordComponent) {
                    this.recordComponent = recordComponent;
                }

                @Override
                @CachedReturnPlugin.Enhance("resolved")
                protected Generic resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected AnnotationReader getAnnotationReader() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A lazy projection that applies a visitor only when resolving the generic type but not when reading the erasure.
             */
            public static class WithResolvedErasure extends LazyProjection.WithEagerNavigation {

                /**
                 * The unresolved generic type.
                 */
                private final Generic delegate;

                /**
                 * The visitor to apply for resolving the generic type.
                 */
                private final Visitor<? extends Generic> visitor;

                /**
                 * The annotation source to apply.
                 */
                private final AnnotationSource annotationSource;

                /**
                 * Creates a lazy projection with a resolved erasure that retains the delegates type annotations.
                 *
                 * @param delegate The unresolved generic type.
                 * @param visitor  The visitor to apply for resolving the generic type.
                 */
                public WithResolvedErasure(Generic delegate, Visitor<? extends Generic> visitor) {
                    this(delegate, visitor, delegate);
                }

                /**
                 * Creates a lazy projection with a resolved erasure.
                 *
                 * @param delegate         The unresolved generic type.
                 * @param visitor          The visitor to apply for resolving the generic type.
                 * @param annotationSource The annotation source representing this type's type annotations.
                 */
                public WithResolvedErasure(Generic delegate, Visitor<? extends Generic> visitor, AnnotationSource annotationSource) {
                    this.delegate = delegate;
                    this.visitor = visitor;
                    this.annotationSource = annotationSource;
                }

                public AnnotationList getDeclaredAnnotations() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public TypeDescription asErasure() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                @CachedReturnPlugin.Enhance("resolved")
                protected Generic resolve() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A builder for creating describing a generic type as a {@link Generic}.
         */
        @HashCodeAndEqualsPlugin.Enhance
        abstract class Builder {

            /**
             * Represents an undefined {@link java.lang.reflect.Type} within a build step.
             */
            @AlwaysNull
            private static final java.lang.reflect.Type UNDEFINED = null;

            /**
             * The type annotations of the current annotated type.
             */
            protected final List<? extends AnnotationDescription> annotations;

            /**
             * Creates a new builder for a generic type description.
             *
             * @param annotations The type annotations of the current annotated type.
             */
            protected Builder(List<? extends AnnotationDescription> annotations) {
                this.annotations = annotations;
            }

            public static Builder of(java.lang.reflect.Type type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder of(TypeDescription.Generic typeDescription) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder rawType(Class<?> type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder rawType(TypeDescription type) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder rawType(Class<?> type, @MaybeNull Generic ownerType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder rawType(TypeDescription type, @MaybeNull Generic ownerType) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Generic unboundWildcard() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Generic unboundWildcard(Annotation... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Generic unboundWildcard(List<? extends Annotation> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Generic unboundWildcard(AnnotationDescription... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Generic unboundWildcard(Collection<? extends AnnotationDescription> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder typeVariable(String symbol) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder parameterizedType(Class<?> rawType, java.lang.reflect.Type... parameter) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder parameterizedType(Class<?> rawType, List<? extends java.lang.reflect.Type> parameters) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder parameterizedType(Class<?> rawType, @MaybeNull java.lang.reflect.Type ownerType, List<? extends java.lang.reflect.Type> parameters) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder parameterizedType(TypeDescription rawType, TypeDefinition... parameter) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder parameterizedType(TypeDescription rawType, Collection<? extends TypeDefinition> parameters) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public static Builder parameterizedType(TypeDescription rawType, @MaybeNull Generic ownerType, Collection<? extends TypeDefinition> parameters) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardUpperBound() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardUpperBound(Annotation... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardUpperBound(List<? extends Annotation> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardUpperBound(AnnotationDescription... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardUpperBound(Collection<? extends AnnotationDescription> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardLowerBound() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardLowerBound(Annotation... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardLowerBound(List<? extends Annotation> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardLowerBound(AnnotationDescription... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic asWildcardLowerBound(Collection<? extends AnnotationDescription> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Builder asArray() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Builder asArray(int arity) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Builder annotate(Annotation... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Builder annotate(List<? extends Annotation> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Builder annotate(AnnotationDescription... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Builder annotate(Collection<? extends AnnotationDescription> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Creates a new builder for the current type and the applied type annotations.
             *
             * @param annotations Type annotations to be declared by the current type.
             * @return A new builder where the current type declares the supplied type annotations.
             */
            protected abstract Builder doAnnotate(List<? extends AnnotationDescription> annotations);

            public Generic build() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic build(Annotation... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic build(List<? extends Annotation> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic build(AnnotationDescription... annotation) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Generic build(Collection<? extends AnnotationDescription> annotations) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * Builds the generic type.
             *
             * @return The generic type.
             */
            protected abstract Generic doBuild();

            /**
             * A visitor to resolve a generic type to a {@link Builder}.
             */
            protected enum Visitor implements Generic.Visitor<Builder> {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public Builder onGenericArray(Generic genericArray) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Builder onWildcard(Generic wildcard) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Builder onParameterizedType(Generic parameterizedType) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public Builder onTypeVariable(Generic typeVariable) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
                public Builder onNonGenericType(Generic typeDescription) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A generic type builder for building a non-generic type.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class OfNonGenericType extends Builder {

                /**
                 * The type's erasure.
                 */
                private final TypeDescription typeDescription;

                /**
                 * The raw type's (annotated) declaring type or {@code null} if no such type is defined.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final Generic ownerType;

                /**
                 * Creates a builder for a non-generic type.
                 *
                 * @param typeDescription The type's erasure.
                 */
                protected OfNonGenericType(TypeDescription typeDescription) {
                    this(typeDescription, typeDescription.getDeclaringType());
                }

                /**
                 * Creates a builder for a non-generic type.
                 *
                 * @param typeDescription The type's erasure.
                 * @param ownerType       The raw type's raw declaring type or {@code null} if no such type is defined.
                 */
                protected OfNonGenericType(TypeDescription typeDescription, @MaybeNull TypeDescription ownerType) {
                    this(typeDescription, ownerType == null ? Generic.UNDEFINED : ownerType.asGenericType());
                }

                /**
                 * Creates a builder for a non-generic type.
                 *
                 * @param typeDescription The type's erasure.
                 * @param ownerType       The raw type's (annotated) declaring type.
                 */
                protected OfNonGenericType(TypeDescription typeDescription, @MaybeNull Generic ownerType) {
                    this(typeDescription, ownerType, Collections.<AnnotationDescription>emptyList());
                }

                /**
                 * Creates a builder for a non-generic type.
                 *
                 * @param typeDescription The type's erasure.
                 * @param ownerType       The raw type's (annotated) declaring type.
                 * @param annotations     The type's type annotations.
                 */
                protected OfNonGenericType(TypeDescription typeDescription, @MaybeNull Generic ownerType, List<? extends AnnotationDescription> annotations) {
                    super(annotations);
                    this.ownerType = ownerType;
                    this.typeDescription = typeDescription;
                }

                @Override
                protected Builder doAnnotate(List<? extends AnnotationDescription> annotations) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected Generic doBuild() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A generic type builder for building a parameterized type.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class OfParameterizedType extends Builder {

                /**
                 * The raw base type.
                 */
                private final TypeDescription rawType;

                /**
                 * The generic owner type.
                 */
                @MaybeNull
                @HashCodeAndEqualsPlugin.ValueHandling(HashCodeAndEqualsPlugin.ValueHandling.Sort.REVERSE_NULLABILITY)
                private final Generic ownerType;

                /**
                 * The parameter types.
                 */
                private final List<? extends Generic> parameterTypes;

                /**
                 * Creates a builder for a parameterized type.
                 *
                 * @param rawType        The raw base type.
                 * @param ownerType      The generic owner type.
                 * @param parameterTypes The parameter types.
                 */
                protected OfParameterizedType(TypeDescription rawType, @MaybeNull Generic ownerType, List<? extends Generic> parameterTypes) {
                    this(rawType, ownerType, parameterTypes, Collections.<AnnotationDescription>emptyList());
                }

                /**
                 * Creates a builder for a parameterized type.
                 *
                 * @param rawType        The raw base type.
                 * @param ownerType      The generic owner type.
                 * @param parameterTypes The parameter types.
                 * @param annotations    The type's type annotations.
                 */
                protected OfParameterizedType(TypeDescription rawType, @MaybeNull Generic ownerType, List<? extends Generic> parameterTypes, List<? extends AnnotationDescription> annotations) {
                    super(annotations);
                    this.rawType = rawType;
                    this.ownerType = ownerType;
                    this.parameterTypes = parameterTypes;
                }

                @Override
                protected Builder doAnnotate(List<? extends AnnotationDescription> annotations) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected Generic doBuild() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A generic type builder building a generic array type.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class OfGenericArrayType extends Builder {

                /**
                 * The generic component type.
                 */
                private final Generic componentType;

                /**
                 * Creates a type builder for building a generic array type.
                 *
                 * @param componentType The generic component type.
                 */
                protected OfGenericArrayType(Generic componentType) {
                    this(componentType, Collections.<AnnotationDescription>emptyList());
                }

                /**
                 * Creates a type builder for building a generic array type.
                 *
                 * @param componentType The generic component type.
                 * @param annotations   The type's type annotations.
                 */
                protected OfGenericArrayType(Generic componentType, List<? extends AnnotationDescription> annotations) {
                    super(annotations);
                    this.componentType = componentType;
                }

                @Override
                protected Builder doAnnotate(List<? extends AnnotationDescription> annotations) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected Generic doBuild() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }

            /**
             * A generic type builder building a symbolic type variable.
             */
            @HashCodeAndEqualsPlugin.Enhance
            protected static class OfTypeVariable extends Builder {

                /**
                 * The variable's symbol.
                 */
                private final String symbol;

                /**
                 * Creates a new builder for a symbolic type variable.
                 *
                 * @param symbol The variable's symbol.
                 */
                protected OfTypeVariable(String symbol) {
                    this(symbol, Collections.<AnnotationDescription>emptyList());
                }

                /**
                 * Creates a new builder for a symbolic type variable.
                 *
                 * @param symbol      The variable's symbol.
                 * @param annotations The type's type annotations.
                 */
                protected OfTypeVariable(String symbol, List<? extends AnnotationDescription> annotations) {
                    super(annotations);
                    this.symbol = symbol;
                }

                @Override
                protected Builder doAnnotate(List<? extends AnnotationDescription> annotations) {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                protected Generic doBuild() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * An abstract base implementation of a type description.
     */
    abstract class AbstractBase extends TypeVariableSource.AbstractBase implements TypeDescription {

        /**
         * The {@link TypeDefinition#RAW_TYPES_PROPERTY} property.
         */
        public static final boolean RAW_TYPES;

        /*
         * Reads the raw type property.
         */
        static {
            boolean rawTypes;
            try {
                rawTypes = Boolean.parseBoolean(doPrivileged(new GetSystemPropertyAction(RAW_TYPES_PROPERTY)));
            } catch (Exception ignored) {
                rawTypes = false;
            }
            RAW_TYPES = rawTypes;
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
         * Checks if a specific type is assignable to another type where the source type must be a super
         * type of the target type.
         *
         * @param sourceType The source type to which another type is to be assigned to.
         * @param targetType The target type that is to be assigned to the source type.
         * @return {@code true} if the target type is assignable to the source type.
         */
        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        private static boolean isAssignable(TypeDescription sourceType, TypeDescription targetType) {
            // Means that '[sourceType] var = ([targetType]) val;' is a valid assignment. This is true, if:
            // (1) Both types are equal (implies primitive types.)
            if (sourceType.equals(targetType)) {
                return true;
            }
            // (2) For arrays, there are special assignment rules.
            if (targetType.isArray()) {
                return sourceType.isArray() ? isAssignable(sourceType.getComponentType(), targetType.getComponentType()) : sourceType.represents(Object.class) || ARRAY_INTERFACES.contains(sourceType.asGenericType());
            }
            // (3) Interfaces do not extend the Object type but are assignable to the Object type.
            if (sourceType.represents(Object.class)) {
                return !targetType.isPrimitive();
            }
            // (4) The sub type has a super type and this super type is assignable to the super type.
            Generic superClass = targetType.getSuperClass();
            if (superClass != null && sourceType.isAssignableFrom(superClass.asErasure())) {
                return true;
            }
            // (5) If the target type is an interface, any of this type's interfaces might be assignable to it.
            if (sourceType.isInterface()) {
                for (TypeDescription interfaceType : targetType.getInterfaces().asErasures()) {
                    if (sourceType.isAssignableFrom(interfaceType)) {
                        return true;
                    }
                }
            }
            // (6) None of these criteria are true, i.e. the types are not assignable.
            return false;
        }

        public boolean isAssignableFrom(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAssignableFrom(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAssignableTo(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAssignableTo(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInHierarchyWith(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInHierarchyWith(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription asErasure() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Generic asGenericType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Sort getSort() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInstance(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAnnotationValue(Object value) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getInternalName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public int getActualModifiers(boolean superFlag) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public String getGenericSignature() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isModuleType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isSamePackage(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public boolean isVisibleTo(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public boolean isAccessibleTo(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationList getInheritedAnnotations() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public String getActualName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getLongSimpleName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isPrimitiveWrapper() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public boolean isAnnotationReturnType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public boolean isAnnotationValue() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "EC_UNRELATED_CLASS_AND_INTERFACE", justification = "Fits equality contract for type definitions.")
        public boolean represents(java.lang.reflect.Type type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getTypeName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeVariableSource getEnclosingSource() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInferrable() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public <T> T accept(TypeVariableSource.Visitor<T> visitor) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isPackageType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isGenerified() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public int getInnerClassCount() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isInnerClass() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isNestedClass() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription asBoxed() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription asUnboxed() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public Object getDefaultValue() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isNestHost() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isNestMateOf(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isNestMateOf(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isMemberType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isCompileTimeConstant() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isSealed() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public ClassFileVersion getClassFileVersion() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Iterator<TypeDefinition> iterator() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        @CachedReturnPlugin.Enhance("hashCode")
        public int hashCode() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean equals(@MaybeNull Object other) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public String toString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        protected String toSafeString() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * An adapter implementation of a {@link TypeDescription} that
         * describes any type that is not an array or a primitive type.
         */
        public abstract static class OfSimpleType extends TypeDescription.AbstractBase {

            public boolean isPrimitive() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public boolean isArray() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public TypeDescription getComponentType() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getDescriptor() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            public String getCanonicalName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public String getSimpleName() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public StackSize getStackSize() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            /**
             * An implementation of a type description that delegates all properties but the type's name to a delegate.
             */
            public abstract static class WithDelegation extends OfSimpleType {

                /**
                 * Returns the delegate type description to this type instance.
                 *
                 * @return The delegate type description.
                 */
                protected abstract TypeDescription delegate();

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

                @MaybeNull
                public TypeDescription getDeclaringType() {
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

                public TypeList.Generic getTypeVariables() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                public int getModifiers() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean isAbstract() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean isEnum() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean isInterface() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                public boolean isAnnotation() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
                @MaybeNull
                public String getGenericSignature() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }

                @Override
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

                @Override
                @MaybeNull
                public ClassFileVersion getClassFileVersion() {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }
    }

    /**
     * A lazy proxy for representing a {@link TypeDescription} for a loaded type. This proxy is used to
     * avoid locks when Byte Buddy is loaded circularly.
     */
    @HashCodeAndEqualsPlugin.Enhance
    class LazyProxy implements InvocationHandler {

        /**
         * The represented loaded type.
         */
        private final Class<?> type;

        /**
         * Creates a new lazy proxy.
         *
         * @param type The represented loaded type.
         */
        protected LazyProxy(Class<?> type) {
            this.type = type;
        }

        protected static TypeDescription of(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Object invoke(Object proxy, Method method, @MaybeNull Object[] argument) throws Throwable {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A type description implementation that represents a loaded type.
     */
    @SuppressFBWarnings(value = "SE_TRANSIENT_FIELD_NOT_RESTORED", justification = "Field is only used as a cache store and is implicitly recomputed")
    class ForLoadedType extends AbstractBase implements Serializable {

        /**
         * The class's serial version UID.
         */
        private static final long serialVersionUID = 1L;

        /**
         * A dispatcher for invking methods on {@link Class} reflectively.
         */
        private static final Dispatcher DISPATCHER = doPrivileged(JavaDispatcher.of(Dispatcher.class));

        /**
         * A cache of type descriptions for commonly used types to avoid unnecessary allocations.
         */
        private static final Map<Class<?>, TypeDescription> TYPE_CACHE;

        /*
         * Initializes the type cache.
         */
        static {
            TYPE_CACHE = new HashMap<Class<?>, TypeDescription>();
            TYPE_CACHE.put(TargetType.class, new ForLoadedType(TargetType.class));
            TYPE_CACHE.put(Class.class, new ForLoadedType(Class.class));
            TYPE_CACHE.put(Throwable.class, new ForLoadedType(Throwable.class));
            TYPE_CACHE.put(Annotation.class, new ForLoadedType(Annotation.class));
            TYPE_CACHE.put(Object.class, new ForLoadedType(Object.class));
            TYPE_CACHE.put(String.class, new ForLoadedType(String.class));
            TYPE_CACHE.put(Boolean.class, new ForLoadedType(Boolean.class));
            TYPE_CACHE.put(Byte.class, new ForLoadedType(Byte.class));
            TYPE_CACHE.put(Short.class, new ForLoadedType(Short.class));
            TYPE_CACHE.put(Character.class, new ForLoadedType(Character.class));
            TYPE_CACHE.put(Integer.class, new ForLoadedType(Integer.class));
            TYPE_CACHE.put(Long.class, new ForLoadedType(Long.class));
            TYPE_CACHE.put(Float.class, new ForLoadedType(Float.class));
            TYPE_CACHE.put(Double.class, new ForLoadedType(Double.class));
            TYPE_CACHE.put(void.class, new ForLoadedType(void.class));
            TYPE_CACHE.put(boolean.class, new ForLoadedType(boolean.class));
            TYPE_CACHE.put(byte.class, new ForLoadedType(byte.class));
            TYPE_CACHE.put(short.class, new ForLoadedType(short.class));
            TYPE_CACHE.put(char.class, new ForLoadedType(char.class));
            TYPE_CACHE.put(int.class, new ForLoadedType(int.class));
            TYPE_CACHE.put(long.class, new ForLoadedType(long.class));
            TYPE_CACHE.put(float.class, new ForLoadedType(float.class));
            TYPE_CACHE.put(double.class, new ForLoadedType(double.class));
        }

        /**
         * The loaded type this instance represents.
         */
        private final Class<?> type;

        /**
         * Creates a new immutable type description for a loaded type. This constructor should not normally be used.
         * Use {@link ForLoadedType#of(Class)} instead.
         *
         * @param type The type to be represented by this type description.
         */
        public ForLoadedType(Class<?> type) {
            this.type = type;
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

        public static String getName(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public static TypeDescription of(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isAssignableFrom(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isAssignableFrom(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isAssignableTo(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isAssignableTo(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isInHierarchyWith(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isInHierarchyWith(TypeDescription typeDescription) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean represents(java.lang.reflect.Type type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeDescription getComponentType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isArray() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isPrimitive() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isAnnotation() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public Generic getSuperClass() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getInterfaces() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeDescription getDeclaringType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public MethodDescription.InDefinedShape getEnclosingMethod() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getEnclosingType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getDeclaredTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getSimpleName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAnonymousType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isLocalType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isMemberType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @CachedReturnPlugin.Enhance("declaredFields")
        public FieldList<FieldDescription.InDefinedShape> getDeclaredFields() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @CachedReturnPlugin.Enhance("declaredMethods")
        public MethodList<MethodDescription.InDefinedShape> getDeclaredMethods() {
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

        public StackSize getStackSize() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public String getCanonicalName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getDescriptor() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public int getModifiers() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getTypeVariables() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @CachedReturnPlugin.Enhance("declaredAnnotations")
        public AnnotationList getDeclaredAnnotations() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public Generic asGenericType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeDescription getNestHost() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getNestMembers() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isNestHost() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isNestMateOf(Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isNestMateOf(TypeDescription typeDescription) {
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

        @Override
        @MaybeNull
        @CachedReturnPlugin.Enhance("classFileVersion")
        public ClassFileVersion getClassFileVersion() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A dispatcher for using methods of {@link Class} that are not declared for Java 6.
         */
        @JavaDispatcher.Defaults
        @JavaDispatcher.Proxied("java.lang.Class")
        protected interface Dispatcher {

            /**
             * Resolves the annotated super class of the supplied type.
             *
             * @param type The type to resolve.
             * @return The annotated super class of the supplied type or {@code null} if this feature is not supported.
             */
            @MaybeNull
            AnnotatedElement getAnnotatedSuperclass(Class<?> type);

            /**
             * Resolves the annotated interfaces of the supplied type.
             *
             * @param type The type to resolve.
             * @return An array of the type's annotated interfaces or an empty array if this feature is not supported.
             */
            AnnotatedElement[] getAnnotatedInterfaces(Class<?> type);

            /**
             * Returns the specified class's nest host.
             *
             * @param type The class for which to locate the nest host.
             * @return The nest host of the specified class.
             */
            @MaybeNull
            Class<?> getNestHost(Class<?> type);

            /**
             * Returns the nest members of the other class.
             *
             * @param type The type to get the nest members for.
             * @return An array containing all nest members of the specified type's nest group.
             */
            Class<?>[] getNestMembers(Class<?> type);

            /**
             * Returns {@code true} if the specified type is a nest mate of the other type.
             *
             * @param type      The type to evaluate for being a nest mate of another type.
             * @param candidate The candidate type.
             * @return {@code true} if the specified type is a nest mate of the other class.
             */
            boolean isNestmateOf(Class<?> type, Class<?> candidate);

            /**
             * Checks if this type is sealed. This will always be {@code false} if the current VM does
             * not support sealed classes.
             *
             * @param type The type to check
             * @return {@code true} if the supplied type is sealed.
             */
            boolean isSealed(Class<?> type);

            /**
             * Returns the permitted subclasses of the supplied type.
             *
             * @param type The type for which to check the permitted subclasses.
             * @return The permitted subclasses.
             */
            @MaybeNull
            Class<?>[] getPermittedSubclasses(Class<?> type);

            /**
             * Checks if the supplied type is a record.
             *
             * @param type The type to resolve.
             * @return {@code true} if the supplied type is a record.
             */
            boolean isRecord(Class<?> type);

            /**
             * Resolves a type's record components.
             *
             * @param type The type for which to read the record components.
             * @return An array of all declared record components.
             */
            @MaybeNull
            Object[] getRecordComponents(Class<?> type);
        }
    }

    /**
     * A projection for an array type based on an existing {@link TypeDescription}.
     */
    class ArrayProjection extends AbstractBase {

        /**
         * Modifiers that every array in Java implies.
         */
        private static final int ARRAY_IMPLIED = Opcodes.ACC_FINAL | Opcodes.ACC_ABSTRACT;

        /**
         * Modifiers that no array in Java displays.
         */
        private static final int ARRAY_EXCLUDED = Opcodes.ACC_INTERFACE | Opcodes.ACC_ANNOTATION | Opcodes.ACC_STATIC;

        /**
         * The base component type which is itself not an array.
         */
        private final TypeDescription componentType;

        /**
         * The arity of this array.
         */
        private final int arity;

        /**
         * Creates a new array projection.
         *
         * @param componentType The base component type of the array which is itself not an array.
         * @param arity         The arity of this array.
         */
        protected ArrayProjection(TypeDescription componentType, int arity) {
            this.componentType = componentType;
            this.arity = arity;
        }

        public static TypeDescription of(TypeDescription componentType) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public static TypeDescription of(TypeDescription componentType, int arity) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isArray() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeDescription getComponentType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isPrimitive() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public Generic getSuperClass() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getInterfaces() {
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

        public String getSimpleName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public String getCanonicalName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isAnonymousType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isLocalType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @Override
        public boolean isMemberType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public FieldList<FieldDescription.InDefinedShape> getDeclaredFields() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodList<MethodDescription.InDefinedShape> getDeclaredMethods() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public StackSize getStackSize() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationList getDeclaredAnnotations() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public AnnotationList getInheritedAnnotations() {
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

        public String getName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getDescriptor() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @AlwaysNull
        public TypeDescription getDeclaringType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @SuppressFBWarnings(value = "NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE", justification = "Assuming component type for array type.")
        public int getModifiers() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getTypeVariables() {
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

        public TypeList getPermittedSubtypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * <p>
     * A latent type description for a type without methods or fields.
     * </p>
     * <p>
     * <b>Important</b>: This type does not define most of its properties and should only be used as a simple placeholder. For more
     * complex placeholders, use an {@link net.bytebuddy.dynamic.scaffold.InstrumentedType.Default}.
     * </p>
     */
    class Latent extends AbstractBase.OfSimpleType {

        /**
         * The name of the type.
         */
        private final String name;

        /**
         * The modifiers of the type.
         */
        private final int modifiers;

        /**
         * The super type or {@code null} if no such type exists.
         */
        @MaybeNull
        private final Generic superClass;

        /**
         * The interfaces that this type implements.
         */
        private final List<? extends Generic> interfaces;

        /**
         * Creates a new latent type.
         *
         * @param name        The name of the type.
         * @param modifiers   The modifiers of the type.
         * @param superClass  The super type or {@code null} if no such type exists.
         * @param anInterface The interfaces that this type implements.
         */
        public Latent(String name, int modifiers, @MaybeNull Generic superClass, Generic... anInterface) {
            this(name, modifiers, superClass, Arrays.asList(anInterface));
        }

        /**
         * Creates a new latent type.
         *
         * @param name       The name of the type.
         * @param modifiers  The modifiers of the type.
         * @param superClass The super type or {@code null} if no such type exists.
         * @param interfaces The interfaces that this type implements.
         */
        public Latent(String name, int modifiers, @MaybeNull Generic superClass, List<? extends Generic> interfaces) {
            this.name = name;
            this.modifiers = modifiers;
            this.superClass = superClass;
            this.interfaces = interfaces;
        }

        @MaybeNull
        public Generic getSuperClass() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getInterfaces() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodDescription.InDefinedShape getEnclosingMethod() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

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

        public FieldList<FieldDescription.InDefinedShape> getDeclaredFields() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodList<MethodDescription.InDefinedShape> getDeclaredMethods() {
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

        public TypeDescription getDeclaringType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public int getModifiers() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getTypeVariables() {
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

        public TypeList getPermittedSubtypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A type representation of a package description.
     */
    class ForPackageDescription extends AbstractBase.OfSimpleType {

        /**
         * The package to be described as a type.
         */
        private final PackageDescription packageDescription;

        /**
         * Creates a new type description of a package description.
         *
         * @param packageDescription The package to be described as a type.
         */
        public ForPackageDescription(PackageDescription packageDescription) {
            this.packageDescription = packageDescription;
        }

        @MaybeNull
        public Generic getSuperClass() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList.Generic getInterfaces() {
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

        public boolean isAnonymousType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isLocalType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getDeclaredTypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public FieldList<FieldDescription.InDefinedShape> getDeclaredFields() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public MethodList<MethodDescription.InDefinedShape> getDeclaredMethods() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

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

        public boolean isRecord() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public TypeList getPermittedSubtypes() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }

    /**
     * A delegating type description that always attempts to load the super types of a delegate type.
     */
    class SuperTypeLoading extends AbstractBase {

        /**
         * The delegate type description.
         */
        private final TypeDescription delegate;

        /**
         * The class loader to use for loading a super type.
         */
        @MaybeNull
        private final ClassLoader classLoader;

        /**
         * A delegate for loading a type.
         */
        private final ClassLoadingDelegate classLoadingDelegate;

        /**
         * Creates a super type loading type description.
         *
         * @param delegate    The delegate type description.
         * @param classLoader The class loader to use for loading a super type or {@code null} for using the boot loader.
         */
        public SuperTypeLoading(TypeDescription delegate, @MaybeNull ClassLoader classLoader) {
            this(delegate, classLoader, ClassLoadingDelegate.Simple.INSTANCE);
        }

        /**
         * Creates a super type loading type description.
         *
         * @param delegate             The delegate type description.
         * @param classLoader          The class loader to use for loading a super type or {@code null} for using the boot loader.
         * @param classLoadingDelegate A delegate for loading a type.
         */
        public SuperTypeLoading(TypeDescription delegate, @MaybeNull ClassLoader classLoader, ClassLoadingDelegate classLoadingDelegate) {
            this.delegate = delegate;
            this.classLoader = classLoader;
            this.classLoadingDelegate = classLoadingDelegate;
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

        public String getDescriptor() {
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

        public StackSize getStackSize() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isArray() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public boolean isPrimitive() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public TypeDescription getComponentType() {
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
        public TypeDescription getEnclosingType() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        public String getSimpleName() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        @MaybeNull
        public String getCanonicalName() {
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

        @MaybeNull
        @Override
        public ClassFileVersion getClassFileVersion() {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        /**
         * A class loading delegate is responsible for resolving a type given a class loader and a type name.
         */
        public interface ClassLoadingDelegate {

            /**
             * Loads a type.
             *
             * @param name        The type's name,
             * @param classLoader The class loader to load the type from which might be {@code null} to represent the bootstrap class loader.
             * @return The loaded type.
             * @throws ClassNotFoundException If the type could not be found.
             */
            Class<?> load(String name, @MaybeNull ClassLoader classLoader) throws ClassNotFoundException;

            /**
             * A simple class loading delegate that simply loads a type.
             */
            enum Simple implements ClassLoadingDelegate {

                /**
                 * The singleton instance.
                 */
                INSTANCE;

                public Class<?> load(String name, @MaybeNull ClassLoader classLoader) throws ClassNotFoundException {
                    throw new UnsupportedOperationException("STUB: not implemented");
                }
            }
        }

        /**
         * A type projection that attempts to load any super type of the delegate type.
         */
        protected static class ClassLoadingTypeProjection extends TypeDescription.Generic.LazyProjection {

            /**
             * The delegate type description.
             */
            private final Generic delegate;

            /**
             * The class loader to use for loading types which might be {@code null} to represent the bootstrap class loader.
             */
            @MaybeNull
            private final ClassLoader classLoader;

            /**
             * A delegate for loading a type.
             */
            private final ClassLoadingDelegate classLoadingDelegate;

            /**
             * Creates a class loading type description.
             *
             * @param delegate             The delegate type description.
             * @param classLoader          The class loader to use for loading types which might be {@code null} to represent the bootstrap class loader.
             * @param classLoadingDelegate A delegate for loading a type.
             */
            protected ClassLoadingTypeProjection(Generic delegate, @MaybeNull ClassLoader classLoader, ClassLoadingDelegate classLoadingDelegate) {
                this.delegate = delegate;
                this.classLoader = classLoader;
                this.classLoadingDelegate = classLoadingDelegate;
            }

            public AnnotationList getDeclaredAnnotations() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @CachedReturnPlugin.Enhance("erasure")
            public TypeDescription asErasure() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @Override
            protected Generic resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @MaybeNull
            @CachedReturnPlugin.Enhance("superClass")
            public Generic getSuperClass() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            @CachedReturnPlugin.Enhance("interfaces")
            public TypeList.Generic getInterfaces() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public Iterator<TypeDefinition> iterator() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A type list that attempts loading any type.
         */
        protected static class ClassLoadingTypeList extends TypeList.Generic.AbstractBase {

            /**
             * The delegate type list.
             */
            private final TypeList.Generic delegate;

            /**
             * The class loader to use for loading types which might be {@code null} to represent the bootstrap class loader.
             */
            @MaybeNull
            private final ClassLoader classLoader;

            /**
             * A delegate for loading a type.
             */
            private final ClassLoadingDelegate classLoadingDelegate;

            /**
             * Creates a class loading type list.
             *
             * @param delegate             The delegate type list.
             * @param classLoader          The class loader to use for loading types which might be {@code null} to represent the bootstrap class loader.
             * @param classLoadingDelegate A delegate for loading a type.
             */
            protected ClassLoadingTypeList(TypeList.Generic delegate, @MaybeNull ClassLoader classLoader, ClassLoadingDelegate classLoadingDelegate) {
                this.delegate = delegate;
                this.classLoader = classLoader;
                this.classLoadingDelegate = classLoadingDelegate;
            }

            public Generic get(int index) {
                throw new UnsupportedOperationException("STUB: not implemented");
            }

            public int size() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }
}
