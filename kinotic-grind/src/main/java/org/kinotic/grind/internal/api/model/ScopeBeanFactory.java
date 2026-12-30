package org.kinotic.grind.internal.api.model;

import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.HierarchicalBeanFactory;
import org.springframework.beans.factory.config.DependencyDescriptor;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The {@link BeanFactory} of one job scope, chained to its parent scope's. A dependency on a single
 * value whose name is not that of a stored value resolves by type as {@link #getBean(Class)} does:
 * from the nearest scope that holds a value of the type.
 */
public class ScopeBeanFactory extends DefaultListableBeanFactory {

    // The latest value stored under each name. The registry can only remove a value and register the
    // next, and a lookup between the two finds neither, so it keeps the first and lookups read this
    private final Map<String, Object> latest = new ConcurrentHashMap<>();

    public ScopeBeanFactory(BeanFactory parent) {
        super(parent);
    }

    /**
     * Stores the given value under the given name, in place of the value this scope holds for it. A
     * lookup made meanwhile finds one of the two.
     * @param name to store the value under
     * @param value to store
     */
    public synchronized void storeSingleton(String name, Object value) {
        latest.put(name, value);
        if (!containsSingleton(name)) {
            registerSingleton(name, value);
        }
    }

    @Override
    protected Object getSingleton(String beanName, boolean allowEarlyReference) {
        Object ret = latest.get(beanName);
        if (ret == null) {
            ret = super.getSingleton(beanName, allowEarlyReference);
        }
        return ret;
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
