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
 * {@code Range<usize>} with {@code n: usize}), of an inclusive one, whose end
 * is in the range (e.g., {@code 0..=n}, of type {@code RangeInclusive<usize>}),
 * or of one with no end (e.g., {@code 0..}, of type {@code RangeFrom<i32>}),
 * whose value has the fields {@code start} and {@code end} (only {@code start},
 * if the range has no end). A range is moved, and not copied, when assigned.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustRangeType implements RustType, InMemoryType {

	/**
	 * The kinds of ranges, each with its own type in Rust.
	 */
	public enum Kind {

		/**
		 * The ranges with a start and an end, which is not in the range (e.g.,
		 * {@code 0..n}).
		 */
		RANGE("Range"),

		/**
		 * The ranges with a start and an end, which is in the range (e.g.,
		 * {@code 0..=n}).
		 */
		RANGE_INCLUSIVE("RangeInclusive"),

		/**
		 * The ranges with a start and no end (e.g., {@code 0..}).
		 */
		RANGE_FROM("RangeFrom");

		private final String name;

		private Kind(String name) {
			this.name = name;
		}

		/**
		 * Yields the name of the type of the ranges of this kind.
		 *
		 * @return the name of the type (e.g., {@code RangeInclusive})
		 */
		public String getName() {
			return name;
		}
	}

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

	private final Kind kind;

	/**
	 * Builds the type of the ranges of the given kind whose bounds have the
	 * given type.
	 *
	 * @param boundType the type of the bounds
	 * @param kind      the kind of the ranges
	 */
	public RustRangeType(Type boundType, Kind kind) {
		this.boundType = Objects.requireNonNull(boundType);
		this.kind = Objects.requireNonNull(kind);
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
	 * Yields the kind of the ranges of this type.
	 *
	 * @return the kind of the ranges
	 */
	public Kind getKind() {
		return kind;
	}

	/**
	 * A range type can be assigned to another one of the same kind if its
	 * bounds can be assigned to the ones of the other one. Bounds whose type is
	 * not known (e.g., the variables in {@code a..b}) can be assigned to any
	 * type.
	 */
	@Override
	public boolean canBeAssignedTo(Type other) {
		if (other instanceof RustRangeType && kind == ((RustRangeType) other).kind)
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
		return Objects.hash(boundType, kind);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null || getClass() != obj.getClass())
			return false;
		RustRangeType other = (RustRangeType) obj;
		return kind == other.kind && boundType.equals(other.boundType);
	}

	@Override
	public String toString() {
		return kind.getName() + "<" + boundType + ">";
	}
}
