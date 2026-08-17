package net.bpo_remake.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class Class2InstanceMap<T> {

	private final Map<Class<?>, T> map = new ConcurrentHashMap<>();

	public Class2InstanceMap() {
	}

	public void put(T value) {
		if (value == null) {
			return;
		}
		map.put(value.getClass(), value);
	}

	public boolean isEmpty() {
		return map.isEmpty();
	}

	public int containIndex(Class<? extends T> c) {
		return map.containsKey(c) ? 0 : -1;
	}

	public boolean contains(Class<? extends T> c) {
		if (c == null) return false;
		return map.containsKey(c);
	}

	@SuppressWarnings("unchecked")
	public <V extends T> V get(Class<V> c) {
		if (c == null) return null;
		return (V) map.get(c);
	}

	public void remove(Class<? extends T> c) {
		if (c != null) {
			map.remove(c);
		}
	}

	public void iterate(Consumer<T> consumer) {
		map.values().forEach(consumer);
	}

	public int size() {
		return map.size();
	}

	@Override
	public String toString() {
		return map.toString();
	}
}