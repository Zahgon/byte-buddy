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
package net.bytebuddy.fuzz;

import net.bytebuddy.ByteBuddy;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.pool.TypePool;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * <p>
 * Writes a small set of real class files into a directory so that {@link ClassFileParsingFuzzer} starts from valid
 * seeds rather than from random bytes; coverage-guided fuzzing converges far faster this way. The seeds double as
 * positive regression inputs: the parser must handle every one of these well-formed classes without raising an
 * unexpected error.
 * </p>
 * <p>
 * By default the seeds are written into the resource directory that the Jazzer JUnit integration replays for
 * {@code FuzzRegressionTest.classFileParsing}, namely
 * {@code byte-buddy-fuzz/src/test/resources/net/bytebuddy/fuzz/FuzzRegressionTestInputs/classFileParsing}. A different
 * target directory can be supplied as the single command line argument, which is useful when seeding the corpus of the
 * standalone Jazzer driver.
 * </p>
 */
public final class SeedCorpusGenerator {

    /**
     * The class files that are written as seeds. The selection deliberately mixes JDK types of varying complexity with
     * Byte Buddy's own classes so that generic signatures, annotations and a range of constant pool entries are covered.
     */
    private static final Class<?>[] SEED_CLASSES = { Object.class, String.class, Number.class, Integer.class, Enum.class, Runnable.class, List.class, ArrayList.class, HashMap.class, Exception.class, Thread.class, ByteBuddy.class, TypeDescription.class, ClassFileLocator.class, TypePool.class };

    /**
     * The default directory, relative to the repository root, into which seeds are written.
     */
    private static final String DEFAULT_DIRECTORY = "byte-buddy-fuzz/src/test/resources/net/bytebuddy/fuzz/FuzzRegressionTestInputs/classFileParsing";

    /**
     * A constructor that should not be invoked as this class only defines a static entry point.
     */
    private SeedCorpusGenerator() {
        throw new UnsupportedOperationException("This class is not supposed to be instantiated");
    }

    public static void main(String[] arguments) throws IOException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
