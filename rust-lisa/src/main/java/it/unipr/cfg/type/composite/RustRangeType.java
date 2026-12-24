package it.unipr.cfg.type.composite;

import it.unipr.cfg.type.primitive.RustType;
import it.unive.lisa.type.InMemoryType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeSystem;
import it.unive.lisa.type.Untyped;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * The type of a range with a start and an end (e.g., {@code 0..n}, of type
 * {@code Range<usize>} with {@code n: usize}), whose value has the fields
 * {@code start} and {@code end}. A range is moved, and not copied, when
 * assigned.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustRangeType implements RustType, InMemoryType {

	/**
	 * Collection of all range types.
	 */
	private static final Set<RustRangeType> INSTANCES = new HashSet<>();

	/**
	 * Yields the first instance that matches the range type requested, or adds
	 * it if not present.
	 *
	 * @param type the {@link RustRangeType} to look for
	 *
	 * @return the first {@link RustRangeType} inserted of the same kind
	 */
	public static RustRangeType lookup(RustRangeType type) {
		if (!INSTANCES.contains(type))
			INSTANCES.add(type);

		return INSTANCES.stream().filter(x -> x.equals(type)).findFirst().get();
	}

	/**
	 * Removes all instances of range types.
	 */
	public static void clearAll() {
		INSTANCES.clear();
	}

	/**
	 * Yields all instances of range types.
	 *
	 * @return all instances of range types
	 */
	public static Collection<Type> all() {
		return new HashSet<>(INSTANCES);
	}

	private final Type boundType;

	/**
	 * Builds the type of the ranges whose bounds have the given type.
	 *
	 * @param boundType the type of the bounds
	 */
	public RustRangeType(Type boundType) {
		this.boundType = Objects.requireNonNull(boundType);
	}

	/**
	 * Yields the type of the bounds of the ranges of this type.
	 *
	 * @return the type of the bounds
	 */
	public Type getBoundType() {
		return boundType;
	}

	/**
	 * A range type can be assigned to another one if its bounds can be assigned
	 * to the ones of the other one. Bounds whose type is not known (e.g., the
	 * variables in {@code a..b}) can be assigned to any type.
	 */
	@Override
	public boolean canBeAssignedTo(Type other) {
		if (other instanceof RustRangeType)
			return boundType.isUntyped() || boundType.canBeAssignedTo(((RustRangeType) other).boundType);

		return other instanceof Untyped;
	}

	@Override
	public Type commonSupertype(Type other) {
		if (canBeAssignedTo(other))
			return other;

		if (other.canBeAssignedTo(this))
			return this;

		return Untyped.INSTANCE;
	}

	@Override
	public Set<Type> allInstances(TypeSystem types) {
		return new HashSet<>(INSTANCES);
	}

	/**
	 * {@inheritDoc} A range is not {@code Copy} in Rust.
	 */
	@Override
	public boolean isCopiable() {
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hash(boundType);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null || getClass() != obj.getClass())
			return false;
		return boundType.equals(((RustRangeType) obj).boundType);
	}

	@Override
	public String toString() {
		return "Range<" + boundType + ">";
	}
}
