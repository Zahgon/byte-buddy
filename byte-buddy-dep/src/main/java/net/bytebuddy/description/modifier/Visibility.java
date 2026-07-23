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
package net.bytebuddy.description.modifier;

import org.objectweb.asm.Opcodes;

/**
 * Describes a type's, field's or a method's visibility.
 */
public enum Visibility implements ModifierContributor.ForType, ModifierContributor.ForMethod, ModifierContributor.ForField {

    /**
     * A modifier contributor for {@code public} visibility.
     */
    PUBLIC(Opcodes.ACC_PUBLIC),
    /**
     * Modifier for a package-private visibility. (This is the default modifier.)
     */
    PACKAGE_PRIVATE(EMPTY_MASK),
    /**
     * A modifier contributor for {@code protected} visibility.
     */
    PROTECTED(Opcodes.ACC_PROTECTED),
    /**
     * A modifier contributor for {@code private} visibility.
     */
    PRIVATE(Opcodes.ACC_PRIVATE);

    /**
     * The mask the modifier contributor.
     */
    private final int mask;

    /**
     * Creates a new visibility representation.
     *
     * @param mask The modifier mask of this instance.
     */
    Visibility(int mask) {
        this.mask = mask;
    }

    public int getMask() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public int getRange() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isDefault() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isPublic() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isProtected() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isPackagePrivate() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isPrivate() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public Visibility expandTo(Visibility visibility) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
