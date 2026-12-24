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
 * {@code Range<usize>} with {@code n: usize}), or of an inclusive one, whose
 * end is in the range (e.g., {@code 0..=n}, of type
 * {@code RangeInclusive<usize>}), whose value has the fields {@code start} and
 * {@code end}. A range is moved, and not copied, when assigned.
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

	private final boolean inclusive;

	/**
	 * Builds the type of the ranges whose bounds have the given type.
	 *
	 * @param boundType the type of the bounds
	 * @param inclusive whether the end is in the ranges (e.g., {@code 0..=n})
	 */
	public RustRangeType(Type boundType, boolean inclusive) {
		this.boundType = Objects.requireNonNull(boundType);
		this.inclusive = inclusive;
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
	 * Yields whether the end is in the ranges of this type (e.g.,
	 * {@code 0..=n}).
	 *
	 * @return whether the end is in the ranges
	 */
	public boolean isInclusive() {
		return inclusive;
	}

	/**
	 * A range type can be assigned to another one of the same kind (i.e., both
	 * inclusive or not) if its bounds can be assigned to the ones of the other
	 * one. Bounds whose type is not known (e.g., the variables in {@code a..b})
	 * can be assigned to any type.
	 */
	@Override
	public boolean canBeAssignedTo(Type other) {
		if (other instanceof RustRangeType && inclusive == ((RustRangeType) other).inclusive)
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
		return Objects.hash(boundType, inclusive);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null || getClass() != obj.getClass())
			return false;
		RustRangeType other = (RustRangeType) obj;
		return inclusive == other.inclusive && boundType.equals(other.boundType);
	}

	@Override
	public String toString() {
		return (inclusive ? "RangeInclusive<" : "Range<") + boundType + ">";
	}
}
