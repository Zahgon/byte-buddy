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
package net.bytebuddy.matcher;

import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.description.ByteCodeElement;
import net.bytebuddy.description.ModifierReviewable;
import net.bytebuddy.description.NamedElement;
import net.bytebuddy.description.annotation.AnnotationDescription;
import net.bytebuddy.description.annotation.AnnotationList;
import net.bytebuddy.description.annotation.AnnotationSource;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.field.FieldList;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.method.ParameterDescription;
import net.bytebuddy.description.method.ParameterList;
import net.bytebuddy.description.type.TypeDefinition;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.description.type.TypeList;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.utility.JavaModule;
import net.bytebuddy.utility.nullability.MaybeNull;
import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * A utility class that contains a human-readable language for creating {@link net.bytebuddy.matcher.ElementMatcher}s.
 */
public final class ElementMatchers {

    /**
     * A private constructor that must not be invoked.
     */
    private ElementMatchers() {
        throw new UnsupportedOperationException("This class is a utility class and not supposed to be instantiated");
    }

    public static <T> ElementMatcher.Junction<T> failSafe(ElementMatcher<? super T> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> cached(ElementMatcher<? super T> matcher, ConcurrentMap<? super T, Boolean> map) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> cached(ElementMatcher<? super T> matcher, int evictionSize) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> is(@MaybeNull Object value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> is(Field field) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> is(FieldDescription.InDefinedShape field) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> definedField(ElementMatcher<? super FieldDescription.InDefinedShape> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> is(Method method) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> is(Constructor<?> constructor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> is(MethodDescription.InDefinedShape method) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> definedMethod(ElementMatcher<? super MethodDescription.InDefinedShape> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ParameterDescription> ElementMatcher.Junction<T> is(ParameterDescription.InDefinedShape parameter) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ParameterDescription> ElementMatcher.Junction<T> definedParameter(ElementMatcher<? super ParameterDescription.InDefinedShape> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ParameterDescription> ElementMatcher.Junction<T> hasType(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ParameterDescription> ElementMatcher.Junction<T> hasGenericType(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ParameterDescription> ElementMatcher.Junction<T> isMandated() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> is(Type type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationDescription> ElementMatcher.Junction<T> is(Annotation annotation) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> not(ElementMatcher<? super T> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> any() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> none() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> anyOf(Object... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> anyOf(Iterable<?> values) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> anyOf(Type... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> anyOf(Constructor<?>... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> anyOf(Method... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> anyOf(Field... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationDescription> ElementMatcher.Junction<T> anyOf(Annotation... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> noneOf(Object... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<T> noneOf(Iterable<?> values) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> noneOf(Type... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> noneOf(Constructor<?>... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> noneOf(Method... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> noneOf(Field... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationDescription> ElementMatcher.Junction<T> noneOf(Annotation... value) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<Iterable<? extends T>> whereAny(ElementMatcher<? super T> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T> ElementMatcher.Junction<Iterable<? extends T>> whereNone(ElementMatcher<? super T> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription.Generic> ElementMatcher.Junction<T> erasure(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription.Generic> ElementMatcher.Junction<T> erasure(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription.Generic> ElementMatcher.Junction<T> erasure(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends Iterable<? extends TypeDescription.Generic>> ElementMatcher.Junction<T> erasures(Class<?>... type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends Iterable<? extends TypeDescription.Generic>> ElementMatcher.Junction<T> erasures(TypeDescription... type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends Iterable<? extends TypeDescription.Generic>> ElementMatcher.Junction<T> erasures(Iterable<? extends TypeDescription> types) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends Iterable<? extends TypeDescription.Generic>> ElementMatcher.Junction<T> erasures(ElementMatcher<? super Iterable<? extends TypeDescription>> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> isVariable(String symbol) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> isVariable(ElementMatcher<? super NamedElement> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> named(String name) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> namedOneOf(String... names) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> namedIgnoreCase(String name) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> nameStartsWith(String prefix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> nameStartsWithIgnoreCase(String prefix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> nameEndsWith(String suffix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> nameEndsWithIgnoreCase(String suffix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> nameContains(String infix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> nameContainsIgnoreCase(String infix) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement> ElementMatcher.Junction<T> nameMatches(String regex) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement.WithOptionalName> ElementMatcher.Junction<T> isNamed() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends NamedElement.WithDescriptor> ElementMatcher.Junction<T> hasDescriptor(String descriptor) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isDeclaredBy(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isDeclaredBy(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isDeclaredBy(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isDeclaredByGeneric(Type type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isDeclaredByGeneric(TypeDescription.Generic type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isDeclaredByGeneric(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isVisibleTo(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isVisibleTo(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isAccessibleTo(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ByteCodeElement> ElementMatcher.Junction<T> isAccessibleTo(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.OfAbstraction> ElementMatcher.Junction<T> isAbstract() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.OfEnumeration> ElementMatcher.Junction<T> isEnum() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationSource> ElementMatcher.Junction<T> isAnnotatedWith(Class<? extends Annotation> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationSource> ElementMatcher.Junction<T> isAnnotatedWith(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationSource> ElementMatcher.Junction<T> isAnnotatedWith(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationSource> ElementMatcher.Junction<T> declaresAnnotation(ElementMatcher<? super AnnotationDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.OfByteCodeElement> ElementMatcher.Junction<T> isPublic() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.OfByteCodeElement> ElementMatcher.Junction<T> isProtected() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.OfByteCodeElement> ElementMatcher.Junction<T> isPackagePrivate() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.OfByteCodeElement> ElementMatcher.Junction<T> isPrivate() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.OfByteCodeElement> ElementMatcher.Junction<T> isStatic() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable> ElementMatcher.Junction<T> isFinal() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable> ElementMatcher.Junction<T> isSynthetic() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.ForMethodDescription> ElementMatcher.Junction<T> isSynchronized() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.ForMethodDescription> ElementMatcher.Junction<T> isNative() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.ForMethodDescription> ElementMatcher.Junction<T> isStrict() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.ForMethodDescription> ElementMatcher.Junction<T> isVarArgs() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ModifierReviewable.ForMethodDescription> ElementMatcher.Junction<T> isBridge() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> returnsGeneric(Type type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> returnsGeneric(TypeDescription.Generic type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> returns(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> returns(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> returns(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> returnsGeneric(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesGenericArgument(int index, Type type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesGenericArgument(int index, TypeDescription.Generic type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesGenericArgument(int index, ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesGenericArguments(Type... type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesGenericArguments(TypeDefinition... type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesGenericArguments(List<? extends TypeDefinition> types) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesGenericArguments(ElementMatcher<? super Iterable<? extends TypeDescription.Generic>> matchers) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesArgument(int index, Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesArgument(int index, TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesArgument(int index, ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesArguments(Class<?>... type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesArguments(TypeDescription... type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesArguments(Iterable<? extends TypeDescription> types) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesArguments(ElementMatcher<? super Iterable<? extends TypeDescription>> matchers) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesArguments(int length) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> takesNoArguments() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> hasParameters(ElementMatcher<? super Iterable<? extends ParameterDescription>> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> canThrow(Class<? extends Throwable> exceptionType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> canThrow(TypeDescription exceptionType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> declaresGenericException(Type exceptionType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> declaresGenericException(TypeDescription.Generic exceptionType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> declaresException(Class<? extends Throwable> exceptionType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> declaresException(TypeDescription exceptionType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> declaresGenericException(ElementMatcher<? super Iterable<? extends TypeDescription.Generic>> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isOverriddenFrom(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isOverriddenFrom(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isOverriddenFrom(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isOverriddenFromGeneric(Type type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isOverriddenFromGeneric(TypeDescription.Generic type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isOverriddenFromGeneric(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> isInterface() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> isAnnotation() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isMethod() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isConstructor() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isTypeInitializer() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isVirtual() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isDefaultMethod() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isDefaultConstructor() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isMain() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isMain(boolean modernized) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isDefaultFinalizer() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isFinalizer() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isHashCode() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isEquals() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isClone() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isToString() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isSetter() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isSetter(String property) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isSetter(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGenericSetter(Type type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isSetter(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGenericSetter(TypeDescription.Generic type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isSetter(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGenericSetter(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGetter() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGetter(String property) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGetter(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGenericGetter(Type type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGetter(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGenericGetter(TypeDescription.Generic type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGetter(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> isGenericGetter(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> hasMethodName(String internalName) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends MethodDescription> ElementMatcher.Junction<T> hasSignature(MethodDescription.SignatureToken token) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> isSubTypeOf(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> isSubTypeOf(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> isSuperTypeOf(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> isSuperTypeOf(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> hasSuperClass(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> hasGenericSuperClass(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> hasSuperType(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> hasGenericSuperType(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> inheritsAnnotation(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> inheritsAnnotation(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> inheritsAnnotation(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> hasAnnotation(ElementMatcher<? super AnnotationDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> hasClassFileVersionAtLeast(ClassFileVersion classFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDescription> ElementMatcher.Junction<T> hasClassFileVersionAtMost(ClassFileVersion classFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> declaresField(ElementMatcher<? super FieldDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> declaresMethod(ElementMatcher<? super MethodDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> ofSort(TypeDefinition.Sort sort) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> ofSort(ElementMatcher<? super TypeDefinition.Sort> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> isPrimitive() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> isArray() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends TypeDefinition> ElementMatcher.Junction<T> isRecord() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> genericFieldType(Type fieldType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> genericFieldType(TypeDescription.Generic fieldType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> genericFieldType(ElementMatcher<? super TypeDescription.Generic> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> fieldType(Class<?> fieldType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> fieldType(TypeDescription fieldType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> fieldType(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> isVolatile() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends FieldDescription> ElementMatcher.Junction<T> isTransient() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationDescription> ElementMatcher.Junction<T> annotationType(Class<? extends Annotation> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationDescription> ElementMatcher.Junction<T> annotationType(TypeDescription type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationDescription> ElementMatcher.Junction<T> annotationType(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends AnnotationDescription> ElementMatcher.Junction<T> targetsElement(ElementType elementType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ClassLoader> ElementMatcher.Junction<T> isBootstrapClassLoader() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ClassLoader> ElementMatcher.Junction<T> isSystemClassLoader() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ClassLoader> ElementMatcher.Junction<T> isExtensionClassLoader() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ClassLoader> ElementMatcher.Junction<T> isChildOf(@MaybeNull ClassLoader classLoader) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ClassLoader> ElementMatcher.Junction<T> hasChild(ElementMatcher<? super ClassLoader> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ClassLoader> ElementMatcher.Junction<T> isParentOf(@MaybeNull ClassLoader classLoader) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends ClassLoader> ElementMatcher.Junction<T> ofType(ElementMatcher<? super TypeDescription> matcher) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <T extends JavaModule> ElementMatcher.Junction<T> supportsModules() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
