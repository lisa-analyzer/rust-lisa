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
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.UnaryExpression;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.HeapReference;
import it.unive.lisa.symbolic.value.MemoryPointer;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;

/**
 * Rust unary ref expression (e.g., {@code &x}).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustRefExpression extends UnaryExpression {

	private final boolean mutable;

	/**
	 * Builds the unary ref expression.
	 * 
	 * @param cfg      the {@link CFG} where this expression lies
	 * @param location the location where this expression is defined
	 * @param expr     the inner expression
	 * @param mutable  the mutability of the reference
	 */
	public RustRefExpression(CFG cfg, CodeLocation location, Expression expr, boolean mutable) {
		super(cfg, location, "&", Untyped.INSTANCE, expr);
		this.mutable = mutable;
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> fwdUnarySemantics(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			SymbolicExpression expr,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		AnalysisState<A> result = state.bottomExecution();
		for (Type type : analysis.getRuntimeTypesOf(state, expr, this)) {
			RustReferenceType refType = new RustReferenceType(type, mutable);
			if (expr instanceof AllocationSite) {
				// the memory cell of a local variable (see RustVariableRef):
				// the reference points to the cell itself, while a heap
				// reference would yield the pointer the cell might contain
				// (e.g., the one to a struct value, that LiSA copies when
				// assigned)
				MemoryPointer ref = new MemoryPointer(refType, (AllocationSite) expr, getLocation());
				result = result.lub(analysis.smallStepSemantics(state, ref, this));
			} else {
				HeapReference ref = new HeapReference(refType, expr, getLocation());
				result = result.lub(analysis.smallStepSemantics(state, ref, this));
			}
		}

		return result;
	}

	@Override
	protected int compareSameClassAndParams(Statement o) {
		return 0; // no extra fields to compare
	}
}
