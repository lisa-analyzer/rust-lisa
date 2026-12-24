package it.unipr.cfg.type.composite;

import it.unipr.cfg.type.primitive.RustType;
import it.unive.lisa.type.ArrayType;
import it.unive.lisa.type.InMemoryType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeSystem;
import it.unive.lisa.type.Untyped;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Instance of the Rust array type.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustArrayType implements ArrayType, RustType, InMemoryType {

	/**
	 * Collection of all arrays.
	 */
	private static final Set<RustArrayType> INSTANCES = new HashSet<>();

	/**
	 * Yields the first instance that matches array type requested or adds it if
	 * not present.
	 * 
	 * @param type the {@link RustArrayType} to look for
	 * 
	 * @return the first {@link RustArrayType} inserted of the same kind
	 */
	public static RustArrayType lookup(RustArrayType type) {
		if (!INSTANCES.contains(type))
			INSTANCES.add(type);

		return INSTANCES.stream().filter(x -> x.equals(type)).findFirst().get();
	}

	/**
	 * Remove all instances of Rust array types.
	 */
	public static void clearAll() {
		INSTANCES.clear();
	}

	/**
	 * Yields all instances of Rust array types.
	 * 
	 * @return all instances of a Rust array types
	 */
	public static Collection<Type> all() {
		Collection<Type> result = new HashSet<>();
		for (Type t : INSTANCES.toArray(new RustArrayType[0])) {
			result.add(t);
		}
		return result;
	}

	/**
	 * In Rust an array is characterized by type of its elements length, and its
	 * mutability.
	 */
	private final Type contentType;
	private final Integer length;

	/**
	 * Construct the {@link RustArrayType} object.
	 * 
	 * @param contentType the type of the element in the array
	 * @param length      the length of the array
	 */
	public RustArrayType(Type contentType, Integer length) {
		this.contentType = Objects.requireNonNull(contentType);
		this.length = Objects.requireNonNull(length);
	}

	/**
	 * An array type can be assigned to another one with the same length if its
	 * elements can be assigned to the elements of the other one. Untyped
	 * elements (e.g., variables in {@code [a, b]}) have a type that is not
	 * known, and they can be assigned to any type.
	 */
	@Override
	public boolean canBeAssignedTo(Type other) {
		if (other instanceof RustArrayType)
			return (contentType.isUntyped() || contentType.canBeAssignedTo(((RustArrayType) other).contentType))
					&& length.equals(((RustArrayType) other).length);

		return other instanceof Untyped;
	}

	@Override
	public Type commonSupertype(Type other) {
		if (other instanceof RustArrayType && canBeAssignedTo(other))
			return other;
		return Untyped.INSTANCE;
	}

	@Override
	public Set<Type> allInstances(TypeSystem types) {
		Set<Type> instances = new HashSet<>();
		for (RustArrayType array : INSTANCES)
			instances.add(array);

		return instances;
	}

	@Override
	public Type getInnerType() {
		return contentType;
	}

	@Override
	public int getDimensions() {
		if (contentType instanceof RustArrayType)
			return 1 + ((RustArrayType) contentType).getDimensions();

		return 1;
	}

	@Override
	public Type getBaseType() {
		if (contentType instanceof RustArrayType)
			return ((RustArrayType) contentType).getBaseType();

		return contentType;
	}

	@Override
	public int hashCode() {
		return contentType.hashCode() + length;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;

		if (obj == null)
			return false;

		if (getClass() != obj.getClass())
			return false;

		RustArrayType other = (RustArrayType) obj;

		if (contentType == null) {
			if (other.contentType != null)
				return false;
		} else if (!contentType.equals(other.contentType))
			return false;

		if (length == null) {
			if (other.length != null)
				return false;
		} else if (!length.equals(other.length))
			return false;

		return true;
	}

	@Override
	public String toString() {
		return "[" + contentType.toString() + "; " + length.toString() + "]";
	}

	/**
	 * Yields the length of this array type.
	 * 
	 * @return the length of this type
	 */
	public Integer getLength() {
		return length;
	}

	/**
	 * {@inheritDoc} An array can be copied if its elements can (e.g.,
	 * {@code [i32; 3]}, which is then not moved by {@code let v = w;} or by
	 * {@code for e in w}, while {@code [String; 3]} is moved), or if the type
	 * of its elements is not known (e.g., the one of a variable in
	 * {@code [x, 2]}, or the empty array {@code []}), as the elements might be
	 * copied.
	 */
	@Override
	public boolean isCopiable() {
		return contentType.isUntyped()
				|| contentType instanceof RustType && ((RustType) contentType).isCopiable();
	}
}
