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
package net.bytebuddy.utility;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Creates a list representation of two lists as a single, compound list.
 */
public class CompoundList {

    /**
     * A compound list cannot be created.
     */
    private CompoundList() {
        throw new UnsupportedOperationException("This class is a utility class and not supposed to be instantiated");
    }

    public static <S> List<S> of(S left, List<? extends S> right) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <S> List<S> of(List<? extends S> left, S right) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <S> List<S> of(List<? extends S> left, List<? extends S> right) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static <S> List<S> of(List<? extends S> left, List<? extends S> middle, List<? extends S> right) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
