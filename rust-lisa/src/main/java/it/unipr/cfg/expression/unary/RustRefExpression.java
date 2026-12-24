package it.unipr.cfg.expression.unary;

import it.unipr.cfg.type.composite.RustReferenceType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.heap.allocations.AllocationSite;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.heap.HeapReference;
import it.unive.lisa.symbolic.heap.MemoryAllocation;
import it.unive.lisa.symbolic.value.Identifier;
import it.unive.lisa.symbolic.value.MemoryPointer;
import it.unive.lisa.symbolic.value.ValueExpression;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.ArrayList;
import java.util.List;

/**
 * Rust unary ref expression (e.g., {@code &x}).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustRefExpression extends UnaryExpression {

	private final boolean mutable;

	/**
	 * The location of the {@code &} of this expression, where the temporary
	 * location of a value that is not in memory is (e.g., the one of {@code 5}
	 * in {@code &5}).
	 */
	private final CodeLocation operator;

	/**
	 * Builds the unary ref expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param operator the location of the {@code &} of this expression
	 * @param expr     the inner expression
	 * @param mutable  the mutability of the reference
	 */
	public RustRefExpression(CFG cfg, CodeLocation location, CodeLocation operator, Expression expr,
			boolean mutable) {
		super(cfg, location, "&", Untyped.INSTANCE, expr);
		this.mutable = mutable;
		this.operator = operator;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		return reference(interprocedural.getAnalysis(), state, expr, mutable, this, operator);
	}

	/**
	 * Yields the references to a value (e.g., {@code &x}, {@code &mut t.0}, or
	 * a variable bound by {@code ref} in a pattern).
	 *
	 * @param <A>               the kind of {@link AbstractLattice} produced by
	 *                              the domain {@code D}
	 * @param <D>               the kind of {@link AbstractDomain} to run during
	 *                              the analysis
	 * @param analysis          the analysis
	 * @param state             the state where the value has been computed
	 * @param expr              the value
	 * @param mutable           whether the references are mutable
	 * @param pp                the program point where the references are built
	 * @param temporaryLocation the location of the temporary location of a
	 *                              value that is not in memory (e.g., the
	 *                              {@code &} of {@code &5}), distinct from the
	 *                              ones of the other references built by the
	 *                              same expression (e.g., the inner one of
	 *                              {@code &&5})
	 *
	 * @return the state whose execution expressions are the references
	 *
	 * @throws SemanticException if something goes wrong during the computation
	 */
	public static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> reference(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression expr,
			boolean mutable,
			ProgramPoint pp,
			CodeLocation temporaryLocation)
			throws SemanticException {
		CodeLocation location = pp.getLocation();
		AnalysisState<A> result = state.bottomExecution();
		if (expr instanceof ValueExpression && !(expr instanceof Identifier)
				|| expr instanceof MemoryPointer && expr.getStaticType() instanceof RustReferenceType) {
			// a value that is not in memory (e.g., &5, &(a + b), or the
			// reference in &&x): as Rust does, it is stored in a temporary
			// location, which the reference points to
			MemoryAllocation allocation = new MemoryAllocation(expr.getStaticType(), temporaryLocation);
			AnalysisState<A> allocated = analysis.smallStepSemantics(state, allocation, pp);
			HeapReference pointer = new HeapReference(new ReferenceType(expr.getStaticType()), allocation, location);
			for (SymbolicExpression rewritten : analysis.rewrite(allocated, pointer, pp)) {
				if (!(rewritten instanceof MemoryPointer))
					continue;
				AllocationSite temporary = (AllocationSite) ((MemoryPointer) rewritten).getReferencedLocation();
				AnalysisState<A> stored = analysis.assign(allocated, temporary, expr, pp);
				for (Type type : analysis.getRuntimeTypesOf(state, expr, pp))
					result = result.lub(analysis.smallStepSemantics(stored,
							new MemoryPointer(new RustReferenceType(type, mutable), temporary, location), pp));
			}
			return result;
		}

		for (Type type : analysis.getRuntimeTypesOf(state, expr, pp)) {
			RustReferenceType refType = new RustReferenceType(type, mutable);

			// the memory locations of the value: the reference points to the
			// location itself, while a heap reference would yield the
			// pointers the location might contain (e.g., the one to a struct,
			// that LiSA copies when assigned)
			List<AllocationSite> locations = new ArrayList<>();
			if (expr instanceof AllocationSite)
				// the memory cell of a local variable (see RustVariableRef)
				locations.add((AllocationSite) expr);
			else if (expr instanceof AccessChild || expr instanceof HeapDereference)
				// a field of a value (e.g., t.0, s.x), or a dereferenced
				// pointer (*p)
				for (SymbolicExpression rewritten : analysis.rewrite(state, expr, pp))
					if (rewritten instanceof AllocationSite)
						locations.add((AllocationSite) rewritten);

			if (locations.isEmpty())
				result = result.lub(analysis.smallStepSemantics(state, new HeapReference(refType, expr, location), pp));
			else
				for (AllocationSite site : locations)
					result = result.lub(
							analysis.smallStepSemantics(state, new MemoryPointer(refType, site, location), pp));
		}

		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
