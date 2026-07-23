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
package net.bytebuddy.build.gradle;

import groovy.lang.Closure;
import net.bytebuddy.build.Plugin;
import net.bytebuddy.dynamic.ClassFileLocator;
import net.bytebuddy.utility.nullability.MaybeNull;
import net.bytebuddy.utility.nullability.UnknownNull;
import org.gradle.api.Action;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import javax.inject.Inject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.List;

/**
 * A transformation specification to apply during the Gradle plugin's execution.
 */
public class Transformation {

    /**
     * The current project to use.
     */
    @UnknownNull
    private final transient Project project;

    /**
     * A list of arguments that are provided to the plugin for construction.
     */
    private final List<PluginArgument> arguments;

    /**
     * The plugin type.
     */
    @MaybeNull
    private Class<? extends Plugin> plugin;

    /**
     * The fully-qualified name of the plugin type.
     */
    @MaybeNull
    private String pluginName;

    /**
     * Creates a new transformation without configuring a project. This constructor is for
     * internal use only as closures cannot be resolved.
     */
    public Transformation() {
        project = null;
        arguments = new ArrayList<PluginArgument>();
    }

    /**
     * Creates a new transformation.
     *
     * @param project The object factory to use.
     */
    @Inject
    public Transformation(Project project) {
        this.project = project;
        arguments = new ArrayList<PluginArgument>();
    }

    @Input
    public List<PluginArgument> getArguments() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void argument(Closure<?> closure) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void argument(Action<PluginArgument> action) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected List<Plugin.Factory.UsingReflection.ArgumentResolver> makeArgumentResolvers() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Input
    @MaybeNull
    @Optional
    public Class<? extends Plugin> getPlugin() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setPlugin(@MaybeNull Class<? extends Plugin> plugin) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    @Input
    @MaybeNull
    @Optional
    public String getPluginName() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    public void setPluginName(@MaybeNull String pluginName) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected Class<? extends Plugin> toPlugin(@MaybeNull ClassLoader classLoader) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    protected String toPluginName() {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * A class loader that resolves the plugin against a class loader that is a parent of the Byte Buddy plugin's
     * class loader.
     */
    protected static class PluginResolvingClassLoader extends ClassLoader {

        /**
         * The class loader of the user supplied plugin.
         */
        private final ClassLoader classLoader;

        /**
         * The protection domain to resolve.
         */
        private final ProtectionDomain protectionDomain;

        /**
         * Creates a new plugin resolving class loader.
         *
         * @param parent           The parent class loader.
         * @param classLoader      The class loader of the user supplied plugin.
         * @param protectionDomain The protection domain to resolve.
         */
        protected PluginResolvingClassLoader(ClassLoader parent, ClassLoader classLoader, ProtectionDomain protectionDomain) {
            super(parent);
            this.classLoader = classLoader;
            this.protectionDomain = protectionDomain;
        }

        public static Class<?> wrap(ClassLoader parent, Class<?> type) {
            throw new UnsupportedOperationException("STUB: not implemented");
        }

        protected Class<?> findClass(String name) throws ClassNotFoundException {
            throw new UnsupportedOperationException("STUB: not implemented");
        }
    }
}
