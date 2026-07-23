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
package net.bytebuddy;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.bytebuddy.build.AccessControllerPlugin;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.utility.nullability.MaybeNull;
import org.objectweb.asm.Opcodes;
import java.io.IOException;
import java.io.Serializable;
import java.lang.reflect.Method;
import java.security.PrivilegedAction;

/**
 * A wrapper object for representing a validated class file version in the format that is specified by the
 * <a href="https://docs.oracle.com/javase/specs/jvms/se24/html/jvms-4.html">JVMS</a>.
 */
public class ClassFileVersion implements Comparable<ClassFileVersion>, Serializable {

    /**
     * The class's serial version UID.
     */
    private static final long serialVersionUID = 1L;

    /**
     * The minimal class file major version number that is legal.
     */
    protected static final int BASE_VERSION = 44;

    /**
     * The class file version of Java 1.
     */
    public static final ClassFileVersion JAVA_V1 = new ClassFileVersion(Opcodes.V1_1);

    /**
     * The class file version of Java 2.
     */
    public static final ClassFileVersion JAVA_V2 = new ClassFileVersion(Opcodes.V1_2);

    /**
     * The class file version of Java 3.
     */
    public static final ClassFileVersion JAVA_V3 = new ClassFileVersion(Opcodes.V1_3);

    /**
     * The class file version of Java 4.
     */
    public static final ClassFileVersion JAVA_V4 = new ClassFileVersion(Opcodes.V1_4);

    /**
     * The class file version of Java 5.
     */
    public static final ClassFileVersion JAVA_V5 = new ClassFileVersion(Opcodes.V1_5);

    /**
     * The class file version of Java 6.
     */
    public static final ClassFileVersion JAVA_V6 = new ClassFileVersion(Opcodes.V1_6);

    /**
     * The class file version of Java 7.
     */
    public static final ClassFileVersion JAVA_V7 = new ClassFileVersion(Opcodes.V1_7);

    /**
     * The class file version of Java 8.
     */
    public static final ClassFileVersion JAVA_V8 = new ClassFileVersion(Opcodes.V1_8);

    /**
     * The class file version of Java 9.
     */
    public static final ClassFileVersion JAVA_V9 = new ClassFileVersion(Opcodes.V9);

    /**
     * The class file version of Java 10.
     */
    public static final ClassFileVersion JAVA_V10 = new ClassFileVersion(Opcodes.V10);

    /**
     * The class file version of Java 11.
     */
    public static final ClassFileVersion JAVA_V11 = new ClassFileVersion(Opcodes.V11);

    /**
     * The class file version of Java 12.
     */
    public static final ClassFileVersion JAVA_V12 = new ClassFileVersion(Opcodes.V12);

    /**
     * The class file version of Java 13.
     */
    public static final ClassFileVersion JAVA_V13 = new ClassFileVersion(Opcodes.V13);

    /**
     * The class file version of Java 14.
     */
    public static final ClassFileVersion JAVA_V14 = new ClassFileVersion(Opcodes.V14);

    /**
     * The class file version of Java 15.
     */
    public static final ClassFileVersion JAVA_V15 = new ClassFileVersion(Opcodes.V15);

    /**
     * The class file version of Java 16.
     */
    public static final ClassFileVersion JAVA_V16 = new ClassFileVersion(Opcodes.V16);

    /**
     * The class file version of Java 17.
     */
    public static final ClassFileVersion JAVA_V17 = new ClassFileVersion(Opcodes.V17);

    /**
     * The class file version of Java 18.
     */
    public static final ClassFileVersion JAVA_V18 = new ClassFileVersion(Opcodes.V18);

    /**
     * The class file version of Java 19.
     */
    public static final ClassFileVersion JAVA_V19 = new ClassFileVersion(Opcodes.V19);

    /**
     * The class file version of Java 20.
     */
    public static final ClassFileVersion JAVA_V20 = new ClassFileVersion(Opcodes.V20);

    /**
     * The class file version of Java 21.
     */
    public static final ClassFileVersion JAVA_V21 = new ClassFileVersion(Opcodes.V21);

    /**
     * The class file version of Java 22.
     */
    public static final ClassFileVersion JAVA_V22 = new ClassFileVersion(Opcodes.V22);

    /**
     * The class file version of Java 23.
     */
    public static final ClassFileVersion JAVA_V23 = new ClassFileVersion(Opcodes.V23);

    /**
     * The class file version of Java 24.
     */
    public static final ClassFileVersion JAVA_V24 = new ClassFileVersion(Opcodes.V24);

    /**
     * The class file version of Java 25.
     */
    public static final ClassFileVersion JAVA_V25 = new ClassFileVersion(Opcodes.V25);

    /**
     * The class file version of Java 26.
     */
    public static final ClassFileVersion JAVA_V26 = new ClassFileVersion(Opcodes.V26);

    /**
     * The class file version of Java 27.
     */
    public static final ClassFileVersion JAVA_V27 = new ClassFileVersion(Opcodes.V27);

    /**
     * An array of class file versions in their sorting order.
     */
    private static final ClassFileVersion[] CLASS_FILE_VERSIONS = new ClassFileVersion[] { ClassFileVersion.JAVA_V1, ClassFileVersion.JAVA_V2, ClassFileVersion.JAVA_V3, ClassFileVersion.JAVA_V4, ClassFileVersion.JAVA_V5, ClassFileVersion.JAVA_V6, ClassFileVersion.JAVA_V7, ClassFileVersion.JAVA_V8, ClassFileVersion.JAVA_V9, ClassFileVersion.JAVA_V10, ClassFileVersion.JAVA_V11, ClassFileVersion.JAVA_V12, ClassFileVersion.JAVA_V13, ClassFileVersion.JAVA_V14, ClassFileVersion.JAVA_V15, ClassFileVersion.JAVA_V16, ClassFileVersion.JAVA_V17, ClassFileVersion.JAVA_V18, ClassFileVersion.JAVA_V19, ClassFileVersion.JAVA_V20, ClassFileVersion.JAVA_V21, ClassFileVersion.JAVA_V22, ClassFileVersion.JAVA_V23, ClassFileVersion.JAVA_V24, ClassFileVersion.JAVA_V25, ClassFileVersion.JAVA_V26, ClassFileVersion.JAVA_V27 };

    /**
     * A version locator for the executing JVM.
     */
    private static final VersionLocator VERSION_LOCATOR = doPrivileged(VersionLocator.Resolver.INSTANCE);

    /**
     * The version number that is represented by this class file version instance.
     */
    private final int versionNumber;

    /**
     * Creates a wrapper for a given minor-major release of the Java class file format.
     *
     * @param versionNumber The minor-major release number.
     */
    protected ClassFileVersion(int versionNumber) {
        this.versionNumber = versionNumber;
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

    public static ClassFileVersion ofMinorMajor(int versionNumber) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ClassFileVersion ofJavaVersionString(String javaVersionString) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ClassFileVersion ofJavaVersion(int javaVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ClassFileVersion latest() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ClassFileVersion ofThisVm() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @SuppressFBWarnings(value = "REC_CATCH_EXCEPTION", justification = "Exception should not be rethrown but trigger a fallback.")
    public static ClassFileVersion ofThisVm(ClassFileVersion fallback) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ClassFileVersion of(Class<?> type) throws IOException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ClassFileVersion of(Class<?> type, ClassFileLocator classFileLocator) throws IOException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ClassFileVersion of(TypeDescription typeDescription, ClassFileLocator classFileLocator) throws IOException {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public static ClassFileVersion ofClassFile(byte[] binaryRepresentation) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public int getMinorMajorVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public short getMajorVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public short getMinorVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public int getJavaVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isAtLeast(ClassFileVersion classFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isGreaterThan(ClassFileVersion classFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isAtMost(ClassFileVersion classFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isLessThan(ClassFileVersion classFileVersion) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public ClassFileVersion asPreviewVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public boolean isPreviewVersion() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public int compareTo(ClassFileVersion other) {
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

    /**
     * A locator for the executing VM's Java version.
     */
    protected interface VersionLocator {

        /**
         * A suffix that might indicate an early access version of Java.
         */
        String EARLY_ACCESS = "-ea";

        /**
         * A suffix that might indicate an internal version of Java.
         */
        String INTERNAL = "-internal";

        /**
         * The property for reading the current VM's Java version.
         */
        String JAVA_VERSION = "java.version";

        /**
         * Locates the current VM's major version number.
         *
         * @return The current VM's major version number.
         */
        ClassFileVersion resolve();

        /**
         * A resolver for the current VM's class file version.
         */
        enum Resolver implements PrivilegedAction<VersionLocator> {

            /**
             * The singleton instance.
             */
            INSTANCE;

            @SuppressFBWarnings(value = "REC_CATCH_EXCEPTION", justification = "Exception should not be rethrown but trigger a fallback.")
            public VersionLocator run() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * A version locator for a resolved class file version.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Resolved implements VersionLocator {

            /**
             * The resolved class file version.
             */
            private final ClassFileVersion classFileVersion;

            /**
             * Creates a new resolved version locator.
             *
             * @param classFileVersion The resolved class file version.
             */
            protected Resolved(ClassFileVersion classFileVersion) {
                this.classFileVersion = classFileVersion;
            }

            public ClassFileVersion resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }

        /**
         * An unresolved version locator.
         */
        @HashCodeAndEqualsPlugin.Enhance
        class Unresolved implements VersionLocator {

            /**
             * The message of the exception that explains the resolution error.
             */
            private final String message;

            /**
             * Creates an unresolved version locator.
             *
             * @param message The message of the exception that explains the resolution error.
             */
            protected Unresolved(String message) {
                this.message = message;
            }

            public ClassFileVersion resolve() {
                throw new UnsupportedOperationException("STUB: not implemented");
            }
        }
    }
}
