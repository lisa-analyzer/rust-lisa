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
 * {@code &i32}, yielding one of the two references). The operand of the unary
 * minus is dereferenced in the same way (e.g., {@code -r}, with
 * {@code r: &i32}, is {@code -*r}), as Rust implements {@code Neg} for the
 * references to the numbers.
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
	 * referenced by {@code r} in {@code r.abs()}), or the receiver itself for
	 * the types of the receiver that are not references.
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
		return values(analysis, state, receiver, pp, MAX_DEPTH);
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
		Type type = receiver;
		for (int i = 0; i < MAX_DEPTH && type.isPointerType() && !(type instanceof RustPointerType); i++)
			type = type.asPointerType().getInnerType();
		return type.isNumericType() ? type : Untyped.INSTANCE;
	}

	private static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> values(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression receiver,
			ProgramPoint pp,
			int depth)
			throws SemanticException {
		Set<Type> inner = new HashSet<>();
		boolean other = false;
		for (Type type : analysis.getRuntimeTypesOf(state, receiver, pp))
			if (depth > 0 && type.isPointerType() && !(type instanceof RustPointerType))
				inner.add(type.asPointerType().getInnerType());
			else
				other = true;

		AnalysisState<A> result = state.bottomExecution();
		if (other)
			result = result.lub(state.withExecutionExpression(receiver));
		if (!inner.isEmpty()) {
			// a single dereference for all the references the receiver might
			// be (e.g., all the ones of an unknown value)
			HeapDereference deref = new HeapDereference(inner.size() == 1 ? inner.iterator().next()
					: Untyped.INSTANCE, receiver, pp.getLocation());
			AnalysisState<A> sem = analysis.smallStepSemantics(state, deref, pp);
			for (SymbolicExpression location : analysis.rewrite(sem, deref, pp))
				result = result.lub(values(analysis, sem, location, pp, depth - 1));
		}
		return result;
	}
}
