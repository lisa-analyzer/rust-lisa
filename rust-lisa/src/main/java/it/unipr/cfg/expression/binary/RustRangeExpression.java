package it.unipr.cfg.expression.binary;

import it.unipr.cfg.RustTyper;
import it.unipr.cfg.type.composite.RustRangeType;
import it.unipr.cfg.type.composite.RustRangeType.Kind;
import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.BinaryExpression;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.heap.HeapReference;
import it.unive.lisa.symbolic.heap.MemoryAllocation;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Rust range expression (e.g., x..y), or inclusive range expression, whose end
 * is in the range (e.g., x..=y), whose value is a range on the stack with the
 * fields {@code start} and {@code end} (see {@link RustRangeType}). Its bounds
 * have the same type, so that a literal without a suffix has the type of the
 * other bound (e.g., {@code 0} is a {@code usize} in {@code 0..n} with
 * {@code n: usize}).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustRangeExpression extends BinaryExpression {

	/**
	 * The name of the field holding the start of a range.
	 */
	public static final String START = "start";

	/**
	 * The name of the field holding the end of a range.
	 */
	public static final String END = "end";

	private final boolean inclusive;

	/**
	 * Builds the range expression.
	 * 
	 * @param cfg       the {@link CFG} where this expression lies
	 * @param location  the location where this expression is defined
	 * @param left      the start of the range
	 * @param right     the end of the range
	 * @param inclusive whether the end is in the range (e.g., x..=y)
	 */
	public RustRangeExpression(CFG cfg, CodeLocation location,
			Expression left, Expression right, boolean inclusive) {
		super(cfg, location, inclusive ? "..=" : "..",
				RustRangeType.lookup(new RustRangeType(boundType(left, right), inclusive ? Kind.RANGE_INCLUSIVE
						: Kind.RANGE)),
				left, right);
		this.inclusive = inclusive;
	}

	/**
	 * Yields whether the end is in the range (e.g., x..=y).
	 * 
	 * @return whether the end is in the range
	 */
	public boolean isInclusive() {
		return inclusive;
	}

	/**
	 * Yields the type of the bounds of a range, that is, the one of a bound
	 * whose type is known (e.g., {@code usize} in {@code 0..n}, with
	 * {@code n: usize}), or the one of the start otherwise.
	 */
	private static Type boundType(Expression left, Expression right) {
		Type start = left.getStaticType();
		if (start.isUntyped() || start instanceof RustUnconstrainedInt)
			if (!right.getStaticType().isUntyped() && !(right.getStaticType() instanceof RustUnconstrainedInt))
				return right.getStaticType();
		return start;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdBinarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression left,
			SymbolicExpression right,
			StatementStore<A> expressions)
			throws SemanticException {
		return allocate(interprocedural.getAnalysis(), state, this, left, right);
	}

	/**
	 * Yields the value of a range, that is, a reference to a range on the
	 * stack, of the static type of the given expression, whose fields
	 * {@code start} and {@code end} hold the bounds, which have the same type,
	 * so that a literal without a suffix has the integer type that the other
	 * bound is known to have.
	 * 
	 * @param <A>      the kind of {@link AbstractLattice} produced by the
	 *                     domain {@code D}
	 * @param <D>      the kind of {@link AbstractDomain} to run during the
	 *                     analysis
	 * @param analysis the analysis
	 * @param state    the state where the range is built
	 * @param range    the expression building the range
	 * @param start    the start of the range
	 * @param end      the end of the range, or {@code null} if the range has no
	 *                     end (e.g., x..)
	 * 
	 * @return the state with the range, whose computed expression is the
	 *             reference to it
	 * 
	 * @throws SemanticException if something goes wrong during the computation
	 */
	public static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> allocate(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			Expression range,
			SymbolicExpression start,
			SymbolicExpression end)
			throws SemanticException {
		Type type = range.getStaticType();
		CodeLocation location = range.getLocation();
		Type bound = knownType(analysis, state, range, start, end);

		AnalysisState<A> allocated = analysis.smallStepSemantics(state,
				new MemoryAllocation(type, location, true), range);
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression container : allocated.getExecutionExpressions()) {
			HeapReference ref = new HeapReference(new ReferenceType(type), container, location);
			HeapDereference deref = new HeapDereference(type, ref, location);
			AnalysisState<A> current = setField(analysis, allocated, range, deref, START,
					RustTyper.typeLiterals(start, bound));
			if (end != null)
				current = setField(analysis, current, range, deref, END, RustTyper.typeLiterals(end, bound));
			result = result.lub(analysis.smallStepSemantics(current, ref, range));
		}

		return result;
	}

	/**
	 * Yields the integer type that the bounds are known to have (e.g.,
	 * {@code usize} in {@code 0..n}, with {@code n: usize}), if any, and
	 * {@link Untyped} otherwise.
	 */
	private static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> Type knownType(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			Expression range,
			SymbolicExpression start,
			SymbolicExpression end)
			throws SemanticException {
		Set<Type> known = new HashSet<>();
		for (SymbolicExpression bound : end == null ? List.of(start) : List.of(start, end))
			for (Type type : analysis.getRuntimeTypesOf(state, bound, range))
				if (type.isNumericType() && type.asNumericType().isIntegral()
						&& !(type instanceof RustUnconstrainedInt))
					known.add(type);
		return known.size() == 1 ? known.iterator().next() : Untyped.INSTANCE;
	}

	/**
	 * Assigns a value to a field of a range.
	 */
	private static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> setField(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			Expression range,
			HeapDereference deref,
			String field,
			SymbolicExpression value)
			throws SemanticException {
		CodeLocation location = range.getLocation();
		AccessChild child = new AccessChild(Untyped.INSTANCE, deref, new Variable(Untyped.INSTANCE, field, location),
				location);
		AnalysisState<A> accessed = analysis.smallStepSemantics(state, child, range);
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression id : accessed.getExecutionExpressions())
			result = result.lub(analysis.assign(state, id, value, range));
		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return Boolean.compare(inclusive, ((RustRangeExpression) o).inclusive);
	}
}
