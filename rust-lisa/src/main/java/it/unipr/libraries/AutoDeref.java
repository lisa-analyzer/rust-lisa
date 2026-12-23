package it.unipr.libraries;

import it.unipr.cfg.type.primitive.RustPointerType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.value.PushAny;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.HashSet;
import java.util.Set;

/**
 * The automatic dereference of the receiver of a method of a primitive type
 * that no reference has (e.g., {@code r.abs()}, with {@code r: &i32} or
 * {@code r: &&i32}, is {@code (*r).abs()}), as Rust does when looking up the
 * method. The receiver is dereferenced as {@code *r} is (see
 * {@link it.unipr.cfg.expression.unary.RustDerefExpression}), while it is a
 * reference, up to {@value #MAX_DEPTH} times. Raw pointers are not dereferenced
 * automatically. A method that references have as well is not called through
 * this (e.g., {@code r.max(s)}, with {@code r, s: &i32}, is the {@code max} of
 * {@code &i32}, yielding one of the two references).
 * <p>
 * The operands of the operators are dereferenced in the same way, while they
 * are references to numbers, booleans, characters or values of unknown type
 * (see {@link #operandValues}): Rust implements the arithmetic, bitwise and
 * logical operators for the references to the numbers and to the booleans,
 * yielding the result on the values they refer to (e.g., {@code r + 1}, with
 * {@code r: &i32}, is {@code *r + 1}, {@code -r} is {@code -*r}, and
 * {@code !b}, with {@code b: &bool}, is {@code !*b}), and compares two
 * references by the values they refer to (e.g., {@code r < &3} is
 * {@code *r < 3}). The other references (e.g., a string literal, that is a
 * {@code &str}) are operands as they are, except the ones to structs, enum
 * values, tuples and arrays, that are operands of overloaded operators (see
 * {@link #onValues}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public final class AutoDeref {

	/**
	 * The greatest number of references followed from a receiver: a receiver
	 * still reached through a reference after that many is not dereferenced
	 * further (and the method yields an unknown value for it).
	 */
	public static final int MAX_DEPTH = 8;

	private AutoDeref() {
		// only static members
	}

	/**
	 * Yields the given state, whose computed expressions are the values of the
	 * given receiver, reached by following its references (e.g., the integer
	 * referenced by {@code r} in {@code r.abs()}), or the receiver itself if it
	 * might not be a reference (e.g., if it is an unknown value).
	 *
	 * @param <A>      the kind of abstract lattice of the analysis
	 * @param <D>      the kind of abstract domain of the analysis
	 * @param analysis the analysis
	 * @param state    the state where the receiver is evaluated
	 * @param receiver the receiver
	 * @param pp       the program point of the method call
	 *
	 * @return the state computing the values of the receiver
	 *
	 * @throws SemanticException if the dereference fails
	 */
	public static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> values(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression receiver,
			ProgramPoint pp)
			throws SemanticException {
		return values(analysis, state, receiver, pp, MAX_DEPTH, false);
	}

	/**
	 * Yields the given state, whose computed expressions are the values of the
	 * given operand of an operator, reached by following its references to
	 * numbers, booleans, characters or values of unknown type (e.g., the
	 * integer referenced by {@code r} in {@code r + 1}), or the operand itself
	 * if it might not be such a reference (e.g., if it is an unknown value).
	 *
	 * @param <A>      the kind of abstract lattice of the analysis
	 * @param <D>      the kind of abstract domain of the analysis
	 * @param analysis the analysis
	 * @param state    the state where the operand is evaluated
	 * @param operand  the operand
	 * @param pp       the program point of the operator
	 *
	 * @return the state computing the values of the operand
	 *
	 * @throws SemanticException if the dereference fails
	 */
	public static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> operandValues(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression operand,
			ProgramPoint pp)
			throws SemanticException {
		return values(analysis, state, operand, pp, MAX_DEPTH, true);
	}

	/**
	 * The semantics of a binary operator on the values of its operands.
	 *
	 * @param <A> the kind of abstract lattice of the analysis
	 */
	@FunctionalInterface
	public interface BinarySemantics<A extends AbstractLattice<A>> {

		/**
		 * Yields the result of the operator on the given values.
		 *
		 * @param state the state where the operator is evaluated
		 * @param left  the value of the left-hand side
		 * @param right the value of the right-hand side
		 *
		 * @return the state computing the result
		 *
		 * @throws SemanticException if the semantics fails
		 */
		AnalysisState<A> apply(
				AnalysisState<A> state,
				SymbolicExpression left,
				SymbolicExpression right)
				throws SemanticException;
	}

	/**
	 * Yields the lub of the results of a binary operator on all the values of
	 * its operands (see {@link #operandValues}). An operand whose values are
	 * structs, enum values, tuples or arrays (or references to them) is an
	 * operand of an overloaded operator, that is, of a call to a method of a
	 * trait of {@code std::ops} or {@code std::cmp} (e.g., {@code p + 1}, with
	 * {@code impl Add<i32> for P}, {@code p == q}, with
	 * {@code #[derive(PartialEq)]}, or {@code t == (1, 2)}), which is not
	 * modeled: the operator yields an unknown value of the given type on it,
	 * without the effects that the method might have, instead of comparing or
	 * combining where the values are.
	 *
	 * @param <A>        the kind of abstract lattice of the analysis
	 * @param <D>        the kind of abstract domain of the analysis
	 * @param analysis   the analysis
	 * @param state      the state where the operator is evaluated
	 * @param left       the left-hand side
	 * @param right      the right-hand side
	 * @param pp         the program point of the operator
	 * @param overloaded the type of the result of the operator when it is
	 *                       overloaded (e.g., {@code bool} for a comparison)
	 * @param semantics  the semantics of the operator on the values
	 *
	 * @return the state computing the result
	 *
	 * @throws SemanticException if the dereference or the semantics fails
	 */
	public static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> onValues(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			ProgramPoint pp,
			Type overloaded,
			BinarySemantics<A> semantics)
			throws SemanticException {
		AnalysisState<A> result = state.bottomExecution();
		AnalysisState<A> lefts = operandValues(analysis, state, left, pp);
		for (SymbolicExpression leftValue : lefts.getExecutionExpressions()) {
			AnalysisState<A> rights = operandValues(analysis, lefts, right, pp);
			for (SymbolicExpression rightValue : rights.getExecutionExpressions())
				if (isOverloadedOperand(analysis, rights, leftValue, pp)
						|| isOverloadedOperand(analysis, rights, rightValue, pp))
					result = result.lub(
							analysis.smallStepSemantics(rights, new PushAny(overloaded, pp.getLocation()), pp));
				else
					result = result.lub(semantics.apply(rights, leftValue, rightValue));
		}
		return result;
	}

	/**
	 * Yields whether the given value is an operand of an overloaded operator
	 * (see {@link #onValues}): all its types are structs, enums, tuples or
	 * arrays, or references to them. An unknown value, that might be also a
	 * number, is not, and neither is {@code null}, that ends the iterations of
	 * a for loop.
	 */
	private static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> boolean isOverloadedOperand(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression value,
			ProgramPoint pp)
			throws SemanticException {
		Set<Type> types = analysis.getRuntimeTypesOf(state, value, pp);
		return !types.isEmpty() && types.stream().map(AutoDeref::referencedType)
				.allMatch(type -> type.isInMemoryType() && !type.isNullType());
	}

	/**
	 * Yields the numeric type of the values reached from a receiver of the
	 * given static type (e.g., {@code i32} for {@code &i32}), or
	 * {@link Untyped} if they are not numbers (or their type is not known).
	 *
	 * @param receiver the static type of the receiver
	 *
	 * @return the numeric type, or {@link Untyped}
	 */
	public static Type numericType(Type receiver) {
		Type type = referencedType(receiver);
		return type.isNumericType() ? type : Untyped.INSTANCE;
	}

	/**
	 * Yields the type of the values reached by following the references of a
	 * value of the given static type (e.g., {@code bool} for {@code &&bool}),
	 * or the type itself if it is not a reference (raw pointers are not
	 * followed).
	 *
	 * @param type the static type of the value
	 *
	 * @return the type of the referenced values
	 */
	public static Type referencedType(Type type) {
		Type target = type;
		for (int i = 0; i < MAX_DEPTH && target.isPointerType() && !(target instanceof RustPointerType); i++)
			target = target.asPointerType().getInnerType();
		return target;
	}

	/**
	 * Yields whether a value of the given type is dereferenced: a reference
	 * (not a raw pointer), to a scalar or to a value of unknown type if
	 * {@code scalars} holds.
	 */
	private static boolean followed(Type type, boolean scalars) {
		if (!type.isPointerType() || type instanceof RustPointerType)
			return false;
		if (!scalars)
			return true;
		Type target = referencedType(type);
		return target.isNumericType() || target.isBooleanType() || target.isCharacterType() || target.isUntyped();
	}

	private static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> values(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression receiver,
			ProgramPoint pp,
			int depth,
			boolean scalars)
			throws SemanticException {
		Set<Type> types = analysis.getRuntimeTypesOf(state, receiver, pp);
		if (depth < MAX_DEPTH && types.isEmpty())
			// a location that the state does not track (e.g., the temporary
			// of the inner reference of &&6, that the heap might have
			// collected, as it is reachable only from another temporary): an
			// unknown value
			return state.withExecutionExpression(new PushAny(Untyped.INSTANCE, pp.getLocation()));

		// a value is dereferenced only if all its types are references to
		// follow: a Rust value has a single type, so a value that might be
		// also of other types is an unknown one (e.g., the variable of a for
		// loop over a range), whose value is not refined by dereferencing it
		if (depth == 0 || types.isEmpty() || !types.stream().allMatch(type -> followed(type, scalars)))
			return state.withExecutionExpression(receiver);

		Set<Type> inner = new HashSet<>();
		for (Type type : types)
			inner.add(type.asPointerType().getInnerType());
		// a single dereference for all the references the receiver might be
		HeapDereference deref = new HeapDereference(inner.size() == 1 ? inner.iterator().next() : Untyped.INSTANCE,
				receiver, pp.getLocation());
		AnalysisState<A> sem = analysis.smallStepSemantics(state, deref, pp);
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression location : analysis.rewrite(sem, deref, pp))
			result = result.lub(values(analysis, sem, location, pp, depth - 1, scalars));
		return result;
	}
}
