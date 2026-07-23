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
package net.bytebuddy.implementation.bytecode;

import net.bytebuddy.description.type.TypeDefinition;
import java.util.Arrays;
import java.util.Collection;

/**
 * Represents the size of a Java type on the operand stack.
 */
public enum StackSize {

    /**
     * An empty stack size.
     */
    ZERO(0),
    /**
     * A single slot stack size.
     */
    SINGLE(1),
    /**
     * A double slot stack size which is required by {@code long} and {@code double} values.
     */
    DOUBLE(2);

    /**
     * The size of the stack this instance represents.
     */
    private final int size;

    /**
     * Creates a new stack size.
     *
     * @param size The size of the stack this instance represents.
     */
    StackSize(int size) {
        this.size = size;
    }

    public static StackSize of(Class<?> type) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static StackSize of(int size) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static int of(TypeDefinition... typeDefinition) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static int of(Collection<? extends TypeDefinition> typeDefinitions) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public int getSize() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public StackManipulation.Size toIncreasingSize() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public StackManipulation.Size toDecreasingSize() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public StackSize maximum(StackSize stackSize) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
