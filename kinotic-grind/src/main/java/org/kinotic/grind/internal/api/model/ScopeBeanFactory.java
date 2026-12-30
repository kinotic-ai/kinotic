package org.kinotic.grind.internal.api.model;

import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.HierarchicalBeanFactory;
import org.springframework.beans.factory.config.DependencyDescriptor;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * The {@link BeanFactory} of one job scope, chained to its parent scope's. A dependency on a single
 * value whose name is not that of a stored value resolves by type as {@link #getBean(Class)} does:
 * from the nearest scope that holds a value of the type.
 */
public class ScopeBeanFactory extends DefaultListableBeanFactory {

    public ScopeBeanFactory(BeanFactory parent) {
        super(parent);
    }

    /**
     * Registers the given value under the given name, in place of the value of the same class this
     * scope holds for it.
     * @param name to register the value under
     * @param value to register
     * @throws IllegalStateException if this scope holds a value of another class for the name
     */
    public synchronized void storeSingleton(String name, Object value) {
        Object held = getSingleton(name);
        if (held != null && held.getClass() == value.getClass()) {
            // destroySingleton would also remove the beans constructed with the held value, a tasks
            // class instance among them
            removeSingleton(name);
        }
        registerSingleton(name, value);
    }

    @Override
    protected String determineAutowireCandidate(Map<String, Object> candidates, DependencyDescriptor descriptor) {
        Map<String, Object> nearest = new HashMap<>();
        BeanFactory scope = this;
        while (nearest.isEmpty() && scope instanceof HierarchicalBeanFactory current) {
            for (Map.Entry<String, Object> candidate : candidates.entrySet()) {
                if (current.containsLocalBean(candidate.getKey())) {
                    nearest.put(candidate.getKey(), candidate.getValue());
                }
            }
            scope = current.getParentBeanFactory();
        }
        String ret;
        if (nearest.size() == 1) {
            ret = nearest.keySet().iterator().next();
        } else {
            // a dependency registered as resolvable, such as the JobContext, is a bean of no scope
            ret = super.determineAutowireCandidate(nearest.isEmpty() ? candidates : nearest, descriptor);
        }
        return ret;
    }

}
