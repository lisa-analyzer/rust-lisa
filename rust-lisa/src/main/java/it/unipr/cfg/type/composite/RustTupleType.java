package it.unipr.cfg.type.composite;

import it.unipr.cfg.type.composite.enums.RustEnumVariant;
import it.unipr.cfg.type.primitive.RustType;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.type.InMemoryType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeSystem;
import it.unive.lisa.type.Untyped;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Instance of the Rust tuple type.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustTupleType implements RustType, RustEnumVariant, InMemoryType {

	/**
	 * Collection of all parse tuples.
	 */
	private static final Set<RustTupleType> INSTANCES = new HashSet<>();

	/**
	 * Yields the first instance that matches tuple type requested or adds it if
	 * not present.
	 * 
	 * @param type the {@link RustTupleType} to look for
	 * 
	 * @return the first {@link RustTupleType} inserted of the same kind
	 */
	public static RustTupleType lookup(RustTupleType type) {
		if (!INSTANCES.contains(type))
			INSTANCES.add(type);

		return INSTANCES.stream().filter(x -> x.equals(type)).findFirst().get();
	}

	/**
	 * Remove all instances of Rust tuple types.
	 */
	public static void clearAll() {
		INSTANCES.clear();
	}

	/**
	 * Yields all instances of Rust tuple types.
	 * 
	 * @return all instances of a Rust tuple types
	 */
	public static Collection<Type> all() {
		Collection<Type> result = new HashSet<>();
		for (Type t : INSTANCES.toArray(new RustTupleType[0])) {
			result.add(t);
		}
		return result;
	}

	private final List<Type> types;

	/**
	 * Construct the {@link RustTupleType} object.
	 * 
	 * @param types an ordered list of types inside the tuple
	 */
	public RustTupleType(List<Type> types) {
		this.types = Objects.requireNonNull(types);
	}

	/**
	 * A tuple type can be assigned to another one with the same number of
	 * elements if each of its elements can be assigned to the corresponding one
	 * (e.g., the type of {@code (1, 2)} to {@code (i32, i32)}). An untyped
	 * element (e.g., a variable in {@code (a, b)}) has a type that is not
	 * known, and it can be assigned to any type.
	 */
	@Override
	public boolean canBeAssignedTo(Type other) {
		if (other instanceof RustTupleType) {
			List<Type> others = ((RustTupleType) other).types;
			if (others.size() != types.size())
				return false;

			for (int i = 0; i < types.size(); i++)
				if (!types.get(i).isUntyped() && !types.get(i).canBeAssignedTo(others.get(i)))
					return false;

			return true;
		}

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
		Set<Type> instances = new HashSet<>();
		for (RustTupleType tuple : INSTANCES)
			instances.add(tuple);

		return instances;
	}

	@Override
	public int hashCode() {
		return Objects.hash(types);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;

		if (obj == null)
			return false;

		if (getClass() != obj.getClass())
			return false;

		RustTupleType other = (RustTupleType) obj;

		if (types == null) {
			if (other.types != null)
				return false;
		} else if (!types.equals(other.types))
			return false;

		return true;
	}

	@Override
	public String toString() {
		return "(" + types.stream().map(t -> t.toString()).collect(Collectors.joining(", ")) + ")";
	}

	@Override
	public Statement match(Expression toMatch) {
		// TODO too coarse
		return null;
	}

	/**
	 * Yields the list of types inside this tuple.
	 * 
	 * @return the ordered list of types inside the tuple
	 */
	public List<Type> getTypes() {
		return types;
	}

	@Override
	public boolean isCopiable() {
		return true;
	}
}
