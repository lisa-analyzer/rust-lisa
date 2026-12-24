package it.unipr.frontend.visitor;

import static it.unipr.frontend.RustFrontendUtilities.byteStringValue;
import static it.unipr.frontend.RustFrontendUtilities.charValue;
import static it.unipr.frontend.RustFrontendUtilities.floatSuffix;
import static it.unipr.frontend.RustFrontendUtilities.floatValue;
import static it.unipr.frontend.RustFrontendUtilities.getCol;
import static it.unipr.frontend.RustFrontendUtilities.getLine;
import static it.unipr.frontend.RustFrontendUtilities.integerSuffix;
import static it.unipr.frontend.RustFrontendUtilities.integerValue;
import static it.unipr.frontend.RustFrontendUtilities.locationOf;
import static it.unipr.frontend.RustFrontendUtilities.stringValue;

import it.unipr.cfg.expression.RustNextCall;
import it.unipr.cfg.expression.RustRangeFullExpression;
import it.unipr.cfg.expression.RustUnresolvedStaticCall;
import it.unipr.cfg.expression.RustVariableRef;
import it.unipr.cfg.expression.binary.RustAccessMemberExpression;
import it.unipr.cfg.expression.binary.RustArrayAccess;
import it.unipr.cfg.expression.binary.RustRangeExpression;
import it.unipr.cfg.expression.binary.RustTupleAccess;
import it.unipr.cfg.expression.binary.bitwise.RustAndBitwiseExpression;
import it.unipr.cfg.expression.binary.bitwise.RustLeftShiftExpression;
import it.unipr.cfg.expression.binary.bitwise.RustOrBitwiseExpression;
import it.unipr.cfg.expression.binary.bitwise.RustRightShiftExpression;
import it.unipr.cfg.expression.binary.bitwise.RustXorBitwiseExpression;
import it.unipr.cfg.expression.binary.numeric.RustAddExpression;
import it.unipr.cfg.expression.binary.numeric.RustDivExpression;
import it.unipr.cfg.expression.binary.numeric.RustMinusExpression;
import it.unipr.cfg.expression.binary.numeric.RustModExpression;
import it.unipr.cfg.expression.binary.numeric.RustMulExpression;
import it.unipr.cfg.expression.binary.numeric.RustSubExpression;
import it.unipr.cfg.expression.comparison.RustAndExpression;
import it.unipr.cfg.expression.comparison.RustEqualExpression;
import it.unipr.cfg.expression.comparison.RustGreaterEqualExpression;
import it.unipr.cfg.expression.comparison.RustGreaterExpression;
import it.unipr.cfg.expression.comparison.RustLessEqualExpression;
import it.unipr.cfg.expression.comparison.RustLessExpression;
import it.unipr.cfg.expression.comparison.RustNotEqualExpression;
import it.unipr.cfg.expression.comparison.RustOrExpression;
import it.unipr.cfg.expression.literal.RustArrayLiteral;
import it.unipr.cfg.expression.literal.RustBoolean;
import it.unipr.cfg.expression.literal.RustChar;
import it.unipr.cfg.expression.literal.RustEnumLiteral;
import it.unipr.cfg.expression.literal.RustFloat;
import it.unipr.cfg.expression.literal.RustInteger;
import it.unipr.cfg.expression.literal.RustString;
import it.unipr.cfg.expression.literal.RustStructLiteral;
import it.unipr.cfg.expression.literal.RustTupleLiteral;
import it.unipr.cfg.expression.literal.RustUnitLiteral;
import it.unipr.cfg.expression.unary.RustBoxExpression;
import it.unipr.cfg.expression.unary.RustCastExpression;
import it.unipr.cfg.expression.unary.RustDerefExpression;
import it.unipr.cfg.expression.unary.RustDestructuringExpression;
import it.unipr.cfg.expression.unary.RustDoubleRefExpression;
import it.unipr.cfg.expression.unary.RustNotExpression;
import it.unipr.cfg.expression.unary.RustRangeFromExpression;
import it.unipr.cfg.expression.unary.RustRangeToExpression;
import it.unipr.cfg.expression.unary.RustRefExpression;
import it.unipr.cfg.expression.unary.RustTryExpression;
import it.unipr.cfg.pattern.RustBindingPattern;
import it.unipr.cfg.pattern.RustEnumVariantPattern;
import it.unipr.cfg.pattern.RustLiteralPattern;
import it.unipr.cfg.pattern.RustOrPattern;
import it.unipr.cfg.pattern.RustPattern;
import it.unipr.cfg.pattern.RustRangePattern;
import it.unipr.cfg.pattern.RustReferencePattern;
import it.unipr.cfg.pattern.RustStructPattern;
import it.unipr.cfg.pattern.RustTuplePattern;
import it.unipr.cfg.pattern.RustUnknownPattern;
import it.unipr.cfg.pattern.RustWildcardPattern;
import it.unipr.cfg.program.cfg.RustCFG;
import it.unipr.cfg.program.cfg.RustCodeMememberDescriptor;
import it.unipr.cfg.program.cfg.RustParameter;
import it.unipr.cfg.program.unit.RustEnumUnit;
import it.unipr.cfg.program.unit.RustTraitUnit;
import it.unipr.cfg.statement.assignment.RustAssignment;
import it.unipr.cfg.statement.assignment.RustLetAssignment;
import it.unipr.cfg.statement.controlflow.RustBreak;
import it.unipr.cfg.statement.controlflow.RustContinue;
import it.unipr.cfg.statement.unsafe.RustUnsafeEnterStatement;
import it.unipr.cfg.statement.unsafe.RustUnsafeExitStatement;
import it.unipr.cfg.type.composite.RustArrayType;
import it.unipr.cfg.type.composite.RustForeignType;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unipr.cfg.type.composite.RustStructType;
import it.unipr.cfg.type.composite.RustTupleType;
import it.unipr.cfg.type.composite.enums.RustEnumSimpleVariant;
import it.unipr.cfg.type.composite.enums.RustEnumType;
import it.unipr.cfg.type.composite.enums.RustEnumVariant;
import it.unipr.cfg.type.numeric.floating.RustUnconstrainedFloat;
import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unipr.cfg.type.numeric.integer.unsigned.RustU8Type;
import it.unipr.cfg.type.primitive.RustUnitType;
import it.unipr.cfg.utils.RustCFGFactory;
import it.unipr.cfg.utils.keeper.RustAccessResolverKeeper;
import it.unipr.cfg.utils.keeper.RustArrayAccessKeeper;
import it.unipr.cfg.utils.keeper.RustAttributeAccessKeeper;
import it.unipr.cfg.utils.keeper.RustFunctionCallKeeper;
import it.unipr.cfg.utils.keeper.RustFunctionDecoratorKeeper;
import it.unipr.cfg.utils.keeper.RustMethodKeeper;
import it.unipr.cfg.utils.keeper.RustReturnKeeper;
import it.unipr.cfg.utils.keeper.RustTupleAccessKeeper;
import it.unipr.frontend.RustFrontend;
import it.unipr.frontend.RustModule;
import it.unipr.libraries.LibrarySpecificationProvider;
import it.unipr.rust.antlr.RustBaseVisitor;
import it.unipr.rust.antlr.RustLexer;
import it.unipr.rust.antlr.RustParser;
import it.unipr.rust.antlr.RustParser.*;
import it.unive.lisa.program.CodeUnit;
import it.unive.lisa.program.CompilationUnit;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.SourceCodeLocation;
import it.unive.lisa.program.Unit;
import it.unive.lisa.program.annotations.Annotations;
import it.unive.lisa.program.cfg.AbstractCodeMember;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.CodeMember;
import it.unive.lisa.program.cfg.CodeMemberDescriptor;
import it.unive.lisa.program.cfg.Parameter;
import it.unive.lisa.program.cfg.VariableTableEntry;
import it.unive.lisa.program.cfg.edge.Edge;
import it.unive.lisa.program.cfg.edge.ErrorEdge;
import it.unive.lisa.program.cfg.edge.FalseEdge;
import it.unive.lisa.program.cfg.edge.SequentialEdge;
import it.unive.lisa.program.cfg.edge.TrueEdge;
import it.unive.lisa.program.cfg.protection.CatchBlock;
import it.unive.lisa.program.cfg.protection.ProtectedBlock;
import it.unive.lisa.program.cfg.protection.ProtectionBlock;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.NoOp;
import it.unive.lisa.program.cfg.statement.Ret;
import it.unive.lisa.program.cfg.statement.Return;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.VariableRef;
import it.unive.lisa.program.cfg.statement.call.Call.CallType;
import it.unive.lisa.program.cfg.statement.call.UnresolvedCall;
import it.unive.lisa.program.cfg.statement.global.AccessGlobal;
import it.unive.lisa.program.cfg.statement.literal.Literal;
import it.unive.lisa.program.cfg.statement.literal.NullLiteral;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import it.unive.lisa.util.datastructures.graph.GraphVisitor;
import it.unive.lisa.util.frontend.ControlFlowTracker;
import it.unive.lisa.util.frontend.LocalVariableTracker;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;

/**
 * Code member visitor for Rust.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustCodeMemberVisitor extends RustBaseVisitor<Object> {

	/**
	 * The module where the code is, resolving the names it uses.
	 */
	private final RustModule module;

	/**
	 * File path of the Rust program to be analyzed.
	 */
	private final String filePath;

	/**
	 * Reference to the LiSA program that it is currently analyzed.
	 */
	private final Program program;

	/**
	 * Current unit to which code members should be added.
	 */
	private final Unit unit;

	/**
	 * The number of iterators of {@code for} loops built so far, used to give
	 * each loop its own iterator variable
	 */
	private int iterators = 0;

	/**
	 * The {@code break}s and {@code continue}s found in the loops being built,
	 * the innermost loop on top
	 */
	private final Deque<ControlFlowTracker> loops = new LinkedList<>();

	/**
	 * The number of variables holding the scrutinee of a {@code match} built so
	 * far, used to give each {@code match} its own variable
	 */
	private int scrutinees = 0;

	/**
	 * The {@code ?} operators of the code member being built, whose early
	 * returns are added once it is built (see {@link #addEarlyReturns(CFG)})
	 */
	private final List<RustTryExpression> tries = new ArrayList<>();

	/**
	 * The number of variables holding a residual returned by a {@code ?}
	 * operator built so far, used to give each early return its own variable
	 */
	private int residuals = 0;

	/**
	 * Current control-flow graph to which code members should be added.
	 */
	private RustCFG currentCfg;

	/**
	 * The local variables of the code member being built, in the scopes
	 * enclosing the code being visited: when a scope is exited, its variables
	 * are added to the variable table of the cfg, with the statement after
	 * which they are forgotten.
	 */
	private LocalVariableTracker variables;

	/**
	 * The path of the function in which the visited function is declared (e.g.,
	 * {@code main} for {@code fn helper} declared in {@code main}), or
	 * {@code null} if it is not declared in a function.
	 */
	private String enclosing;

	/**
	 * The functions declared in the blocks enclosing the visited code, by their
	 * names, with their paths (e.g., {@code helper} for {@code main::helper}):
	 * they are visible in the whole blocks, also in the functions declared in
	 * them.
	 */
	private Map<String, String> localFunctions = new HashMap<>();

	/**
	 * Function use by {@link removeFrom} for collecting nodes to remove
	 * 
	 * @param nodesList a initially empty list of nodes
	 * @param edgesList a initially empty list of edges
	 * @param node      the node to be considered as root for removal
	 */
	private void visitNodes(List<Statement> nodesList, List<Edge> edgesList, Statement node) {
		currentCfg.getOutgoingEdges(node).stream().forEach(edge -> {
			edgesList.add(edge);
			nodesList.add(edge.getDestination());
			visitNodes(nodesList, edgesList, edge.getDestination());
		});
	}

	/**
	 * Removes every node and edge that is reachable from the given `root`
	 * 
	 * @param node the node to use as `root` for removal
	 */
	private void removeFrom(Statement node) {
		List<Statement> nodes = new ArrayList<Statement>();
		List<Edge> edges = new ArrayList<Edge>();
		visitNodes(nodes, edges, node);

		// getNodes() and getEdges() return copies: nodes and edges are removed
		// through the node list
		edges.forEach(e -> currentCfg.getNodeList().removeEdge(e));
		nodes.forEach(n -> currentCfg.getNodeList().removeNode(n));
		currentCfg.getNodeList().removeNode(node);
	}

	/**
	 * Builds a code member visitor for Rust.
	 * 
	 * @param module the module where the code is
	 * @param unit   current unit to which code members should be added (the
	 *                   module, or a struct, an enum or a trait)
	 */
	public RustCodeMemberVisitor(RustModule module, Unit unit) {
		this.module = module;
		this.filePath = module.getFilePath();
		this.program = module.getProgram();
		this.unit = unit;
	}

	/**
	 * Yields the current control flow graph.
	 * 
	 * @return the current cfg
	 */
	public CFG getCurrentCfg() {
		return currentCfg;
	}

	/**
	 * Yields the current unit.
	 * 
	 * @return the current unit
	 */
	public Unit getUnit() {
		return unit;
	}

	/**
	 * Yields the current file path.
	 * 
	 * @return the current file path
	 */
	public String getFilePath() {
		return filePath;
	}

	/**
	 * The name of the code member initializing the constants and the statics of
	 * a module (see {@link #visitInitializer(CodeLocation, List, List)}).
	 */
	public static final String INITIALIZER = "RUSTLISA_STATICS";

	/**
	 * Yields the code member, named {@value #INITIALIZER}, setting the
	 * constants and the statics of the unit (a module, or a type or a trait,
	 * for their associated constants) that are not read as constant values
	 * (e.g., a struct, or a mutable static) to their initial values: it calls
	 * the ones of the modules, the types and the traits declared in the unit,
	 * then assigns each constant and static its initializer. The one of the
	 * crate is called at the start of {@code main}, as their values are set
	 * before running the program.
	 *
	 * @param location the location of the unit
	 * @param modules  the units declared in the unit that have an initializer
	 *                     (modules, types and traits), with the locations of
	 *                     their declarations
	 * @param globals  the declarations of the constants and the statics to
	 *                     initialize, with their globals
	 *
	 * @return the code member
	 */
	public CFG visitInitializer(CodeLocation location, List<Pair<CodeLocation, Unit>> modules,
			List<Pair<ParserRuleContext, Global>> globals) {
		CodeMemberDescriptor descriptor = new CodeMemberDescriptor(location, unit, false, INITIALIZER,
				RustUnitType.getInstance(), new Parameter[0]);
		currentCfg = new RustCFG(descriptor, false);
		variables = new LocalVariableTracker(currentCfg, descriptor);

		List<Statement> statements = new ArrayList<>();
		for (Pair<CodeLocation, Unit> module : modules)
			statements.add(new UnresolvedCall(currentCfg, module.getLeft(), CallType.STATIC,
					module.getRight().getName(), INITIALIZER, RustFrontend.EVALUATION_ORDER,
					RustUnitType.getInstance()));

		for (Pair<ParserRuleContext, Global> global : globals) {
			ParserRuleContext declaration = global.getLeft();
			ExprContext init;
			if (declaration instanceof Const_declContext)
				init = ((Const_declContext) declaration).expr();
			else if (declaration instanceof Static_declContext)
				init = ((Static_declContext) declaration).expr();
			else
				// the default value of a constant of a trait
				init = ((Trait_itemContext) declaration).const_default().expr();
			CodeLocation declared = locationOf(declaration, filePath);
			statements.add(new RustAssignment(currentCfg, declared,
					new AccessGlobal(currentCfg, declared, unit, global.getRight()),
					global.getRight().getStaticType(), visitExpr(init)));
		}
		statements = inDependencyOrder(statements);
		statements.add(new Ret(currentCfg, location));

		Statement last = null;
		for (Statement statement : statements) {
			currentCfg.addNode(statement);
			if (last == null)
				currentCfg.getEntrypoints().add(statement);
			else
				currentCfg.addEdge(new SequentialEdge(last, statement));
			last = statement;
		}
		return currentCfg;
	}

	/**
	 * Yields the given statements of an initializer (calls to the initializers
	 * of modules, types and traits, and assignments of constants and statics)
	 * in an order where each one follows the ones assigning the constants and
	 * the statics it reads (e.g., {@code const D: i32 = E + 1;} after
	 * {@code const E: i32 = f(4);}, or a call to the initializer of a module
	 * after the assignment of a constant of this module read by one of the
	 * module), as Rust evaluates them regardless of the order of their
	 * declarations. Statements that do not depend on each other keep their
	 * order. The ones depending on each other (e.g., a module reading a
	 * constant of this one that reads a constant of the module) keep it as
	 * well: one of them reads a constant that is not set yet, that is an
	 * unknown value.
	 */
	private List<Statement> inDependencyOrder(List<Statement> statements) {
		List<Set<Global>> assigned = new ArrayList<>();
		List<Set<Global>> read = new ArrayList<>();
		for (Statement statement : statements) {
			Set<Global> a = new HashSet<>(), r = new HashSet<>();
			globalsOf(statement, a, r, new HashSet<>());
			assigned.add(a);
			read.add(r);
		}

		List<Statement> ordered = new ArrayList<>();
		List<Integer> remaining = new ArrayList<>();
		for (int i = 0; i < statements.size(); i++)
			remaining.add(i);
		while (!remaining.isEmpty()) {
			// the first statement reading nothing that the remaining ones
			// assign, or the first one if they all do
			int next = remaining.get(0);
			for (int i : remaining)
				if (remaining.stream().noneMatch(j -> j != i && !Collections.disjoint(read.get(i), assigned.get(j)))) {
					next = i;
					break;
				}
			ordered.add(statements.get(next));
			remaining.remove(Integer.valueOf(next));
		}
		return ordered;
	}

	/**
	 * Collects the constants and the statics assigned and read by the given
	 * statement of an initializer, and by the initializers it calls.
	 */
	private void globalsOf(Statement statement, Set<Global> assigned, Set<Global> read, Set<Unit> visited) {
		if (statement instanceof UnresolvedCall && ((UnresolvedCall) statement).getTargetName().equals(INITIALIZER)) {
			Unit callee = program.getUnit(((UnresolvedCall) statement).getQualifier());
			if (callee != null && visited.add(callee))
				for (CodeMember member : callee.getCodeMembersByName(INITIALIZER))
					if (member instanceof CFG)
						for (Statement node : ((CFG) member).getNodes())
							globalsOf(node, assigned, read, visited);
			return;
		}

		Statement reading = statement;
		if (statement instanceof RustAssignment && ((RustAssignment) statement).getLeft() instanceof AccessGlobal) {
			assigned.add(((AccessGlobal) ((RustAssignment) statement).getLeft()).getTarget());
			reading = ((RustAssignment) statement).getRight();
		}
		reading.accept(new GraphVisitor<CFG, Statement, Edge, Set<Global>>() {
			@Override
			public boolean visit(Set<Global> tool, CFG graph, Statement node) {
				if (node instanceof AccessGlobal)
					tool.add(((AccessGlobal) node).getTarget());
				return true;
			}
		}, read);
	}

	@Override
	public CFG visitFn_decl(Fn_declContext ctx) {
		RustCFGFactory factory = new RustCFGFactory();

		RustFunctionDecoratorKeeper decorators = visitFn_head(ctx.fn_head());
		factory.setDecorators(decorators);

		Type returnType = RustUnitType.getInstance();
		if (ctx.fn_rtype() != null)
			returnType = new RustTypeVisitor(module, unit).visitFn_rtype(ctx.fn_rtype());

		if (returnType.isInMemoryType())
			returnType = new ReferenceType(returnType);

		List<RustParameter> parameters = new ArrayList<>();
		if (ctx.param_list() != null)
			parameters = visitParam_list(ctx.param_list());
		Parameter[] parametersArray = parameters.toArray(new Parameter[0]);

		// a function declared in a function is named after its path (e.g.,
		// main::helper)
		String name = enclosing == null ? decorators.getName() : enclosing + "::" + decorators.getName();
		CodeMemberDescriptor cfgDesc = new CodeMemberDescriptor(locationOf(ctx, filePath), unit, false, name,
				returnType, parametersArray);
		factory.setDescriptor(cfgDesc);

		RustCFG rustCFG = factory.produce();
		currentCfg = rustCFG;
		variables = new LocalVariableTracker(rustCFG, cfgDesc);
		collectBorrowedVariables(ctx.block_with_inner_attrs(), parametersArray);

		Pair<Statement, Statement> block = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());
		currentCfg.getEntrypoints().add(storeBorrowedParameters(block.getLeft(), parametersArray));

		rustCFG.finalize(ctx);
		addEarlyReturns(rustCFG);

		if (cfgDesc.getName().equals("main") && module.isRoot())
			program.getEntryPoints().add(rustCFG);

		return rustCFG;
	}

	@Override
	public Object visitVisibility(VisibilityContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitVisibility_restriction(Visibility_restrictionContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Expression visitItem_macro_use(Item_macro_useContext ctx) {
		Expression macroPath = visitItem_macro_path(ctx.item_macro_path());

		if (ctx.ident() != null)
			// TODO skipping for now because the ident here is used only in
			// macro definition and not in macro calls
			throw new UnsupportedOperationException("Ident " + ctx.ident().getText()
					+ " is used only in macro definition, which is a feature that is currently not supported");

		List<Expression> arguments = visitItem_macro_tail(ctx.item_macro_tail());

		return new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC, null,
				macroPath.toString() + "!", RustFrontend.EVALUATION_ORDER, callType(macroPath.toString() + "!"),
				arguments.toArray(new Expression[0]));
	}

	/**
	 * Stores the parameters whose address is taken (see
	 * {@link #collectBorrowedVariables(ParseTree, Parameter[])}) in their
	 * memory cells before the body of the function, as a {@code let} does for
	 * the other variables (e.g., {@code let v = v} for a parameter {@code v}),
	 * at the location of the parameter.
	 *
	 * @param body    the first statement of the body of the function
	 * @param formals the parameters of the function
	 *
	 * @return the first statement of the function
	 */
	private Statement storeBorrowedParameters(Statement body, Parameter[] formals) {
		Statement next = body;
		for (int i = formals.length - 1; i >= 0; i--) {
			Parameter formal = formals[i];
			if (!currentCfg.isBorrowed(formal.getName()))
				continue;

			CodeLocation location = formal.getLocation();
			boolean mutable = formal instanceof RustParameter && ((RustParameter) formal).isMutable();
			RustLetAssignment store = new RustLetAssignment(currentCfg, location,
					new RustVariableRef(currentCfg, location, formal.getName(), mutable, formal.getStaticType()),
					new VariableRef(currentCfg, location, formal.getName(), formal.getStaticType()));
			currentCfg.addNode(store);
			currentCfg.addEdge(new SequentialEdge(store, next));
			next = store;
		}
		return next;
	}

	/**
	 * Registers in {@link #currentCfg} the local variables whose address is
	 * taken in the given body, that is, the variables {@code x} appearing in
	 * {@code &x}, {@code &mut x}, {@code &&x} or {@code &x[..]}, and the
	 * receivers of method calls. Parameters are registered only in the first
	 * case, and {@code self} never (it is already a reference, or a value
	 * passed by the caller).
	 * 
	 * @param body    the body of the function
	 * @param formals the parameters of the function
	 */
	private void collectBorrowedVariables(ParseTree body, Parameter[] formals) {
		Set<String> names = new HashSet<>();
		for (Parameter formal : formals)
			names.add(formal.getName());

		Deque<ParseTree> ws = new LinkedList<>();
		ws.push(body);
		while (!ws.isEmpty()) {
			ParseTree tree = ws.pop();
			if (tree instanceof Fn_declContext)
				// a function declared in the body, whose variables are its own
				continue;

			ParseTree operand = null;
			if (tree instanceof Pre_exprContext)
				operand = ((Pre_exprContext) tree).pre_expr();
			else if (tree instanceof Pre_expr_no_structContext)
				operand = ((Pre_expr_no_structContext) tree).pre_expr_no_struct();

			if (operand != null) {
				String operator = tree.getChild(0).getText();
				// a slice starting from the first element of an array borrows
				// the whole array (e.g., &arr[..] or &mut arr[..2], see
				// RustArrayAccess)
				String name = operand.getText().replaceFirst("^(.*)\\[(0)?\\.\\.[^\\[\\]]*\\]$", "$1");
				if ((operator.equals("&") || operator.equals("&&"))
						&& name.matches("[A-Za-z_][A-Za-z0-9_]*") && !name.equals("self"))
					currentCfg.addBorrowedVariable(name);
			}

			// the receiver of a method call is borrowed implicitly when the
			// method takes &self or &mut self
			ParseTree receiver = null;
			Post_expr_tailContext tail = null;
			if (tree instanceof Post_exprContext) {
				receiver = ((Post_exprContext) tree).post_expr();
				tail = ((Post_exprContext) tree).post_expr_tail();
			} else if (tree instanceof Post_expr_no_structContext) {
				receiver = ((Post_expr_no_structContext) tree).post_expr_no_struct();
				tail = ((Post_expr_no_structContext) tree).post_expr_tail();
			}

			if (receiver != null && tail != null && tail.ident() != null && tail.getChild(0).getText().equals(".")) {
				boolean call = false;
				for (int i = 0; i < tail.getChildCount(); i++)
					call |= tail.getChild(i).getText().equals("(");
				String name = receiver.getText();
				if (call && name.matches("[A-Za-z_][A-Za-z0-9_]*") && !names.contains(name))
					currentCfg.addBorrowedVariable(name);
			}

			for (int i = 0; i < tree.getChildCount(); i++)
				ws.push(tree.getChild(i));
		}
	}

	/**
	 * Yields the static type of a call to the given macro or unqualified
	 * function, used as the type of its result when the call cannot be resolved
	 * to a cfg: {@code println!} returns the unit type, and extern functions
	 * return their declared type. In all other cases, the type is unknown.
	 * 
	 * @param targetName the name of the macro (with the trailing {@code !}) or
	 *                       of the function
	 * 
	 * @return the static type of the call
	 */
	private Type callType(String targetName) {
		if (targetName.equals("println!"))
			return RustUnitType.getInstance();

		// extern blocks are visited before everything else, and their unit is
		// an ancestor of the unit of the file
		for (Unit u : program.getUnits())
			if (u instanceof CompilationUnit)
				for (CompilationUnit ancestor : ((CompilationUnit) u).getImmediateAncestors())
					if (ancestor.getName().equals("extern"))
						// there is no overloading in Rust
						for (CodeMember extern : ancestor.getCodeMembersByName(targetName))
							return extern.getDescriptor().getReturnType();

		return Untyped.INSTANCE;
	}

	@Override
	public Expression visitItem_macro_path(Item_macro_pathContext ctx) {
		if (ctx.item_macro_path_parent() != null) {
			Expression parent = visitItem_macro_path_parent(ctx.item_macro_path_parent());
			Expression child = new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.ident().getText(), false);

			Global global = new Global(locationOf(ctx, filePath), program, child.toString(), true);
			// TODO check if the toString is enough or it needs something else
			Unit unit = program.getUnit(parent.toString());

			return new AccessGlobal(currentCfg, locationOf(ctx, filePath), unit, global);
		}

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.ident().getText(), false);
	}

	@Override
	public Expression visitItem_macro_path_parent(Item_macro_path_parentContext ctx) {
		if (ctx.getChild(0).getText().equals("self"))
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "self", false);
		else if (ctx.item_macro_path_parent() == null)
			return visitItem_macro_path_segment(ctx.item_macro_path_segment());

		Expression child = visitItem_macro_path_segment(ctx.item_macro_path_segment());
		Expression parent = visitItem_macro_path_parent(ctx.item_macro_path_parent());

		Global global = new Global(locationOf(ctx, filePath), program, child.toString(), true);
		// TODO check if the toString is enough or it needs something else
		Unit unit = program.getUnit(parent.toString());

		return new AccessGlobal(currentCfg, locationOf(ctx, filePath), unit, global);
	}

	@Override
	public Expression visitItem_macro_path_segment(Item_macro_path_segmentContext ctx) {
		if (ctx.getText().equals("super"))
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "super", false);

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.ident().getText(), false);
	}

	@Override
	public List<Expression> visitItem_macro_tail(Item_macro_tailContext ctx) {
		if (ctx.tt_parens() != null)
			return visitTt_parens(ctx.tt_parens());
		else if (ctx.tt_brackets() != null)
			return visitTt_brackets(ctx.tt_brackets());
		else
			return visitTt_block(ctx.tt_block());
	}

	@Override
	public Object visitExtern_crate(Extern_crateContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_decl(Use_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_path(Use_pathContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_suffix(Use_suffixContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_item(Use_itemContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUse_item_list(Use_item_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitRename(RenameContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitMod_decl_short(Mod_decl_shortContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitMod_decl(Mod_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitExtern_mod(Extern_modContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Void visitForeign_item(Foreign_itemContext ctx) {
		if (ctx.foreign_item_tail() != null) {
			visitForeign_item_tail(ctx.foreign_item_tail());

			return null;
		} else
			throw new UnsupportedOperationException(
					"As of now, this frontend supports only foreign function interfaces and nothing more. Unsable to parse this program");
	}

	@Override
	public Void visitForeign_item_tail(Foreign_item_tailContext ctx) {
		if (ctx.foreign_fn_decl() != null) {
			CodeMemberDescriptor foreignSignature = visitForeign_fn_decl(ctx.foreign_fn_decl());

			unit.addCodeMember(new AbstractCodeMember(foreignSignature));
		} else if (ctx.children.get(0).getText().equals("static")) {

			// TODO: figure out how to insert mutable in Globals
			boolean mutable = false;
			if (ctx.children.get(1).getText().equals("mut"))
				mutable = true;

			Type type = new RustTypeVisitor(module, unit).visitTy_sum(ctx.ty_sum());
			unit.addGlobal(new Global(locationOf(ctx, filePath), unit, ctx.ident().getText(), true, type));
		} else if (ctx.children.get(0).getText().equals("type")) {
			RustForeignType foreignType = new RustForeignType(ctx.ident().getText());
			RustForeignType.lookup(ctx.ident().getText(), foreignType);

		} else
			throw new UnsupportedOperationException(
					"As of now, this frontend supports only foreign function interfaces and nothing more. Unsable to parse this program");

		return null;
	}

	@Override
	public Object visitStatic_decl(Static_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CFG visitMethod_decl(Method_declContext ctx) {
		RustCFGFactory factory = new RustCFGFactory();

		RustFunctionDecoratorKeeper decorators = visitFn_head(ctx.fn_head());
		factory.setDecorators(decorators);

		Type returnType = RustUnitType.getInstance();
		if (ctx.fn_rtype() != null)
			returnType = new RustTypeVisitor(module, unit).visitFn_rtype(ctx.fn_rtype());

		if (returnType.isInMemoryType())
			returnType = new ReferenceType(returnType);

		List<RustParameter> parameters = new ArrayList<>();
		if (ctx.method_param_list() != null)
			parameters = visitMethod_param_list(ctx.method_param_list());
		Parameter[] parametersArray = parameters.toArray(new Parameter[0]);

		boolean isInstance = false;
		if (parameters.size() > 0 && parameters.get(0) != null && parameters.get(0).getName().equals("self"))
			isInstance = true;

		CodeMemberDescriptor cfgDesc = new CodeMemberDescriptor(locationOf(ctx, filePath), unit, isInstance,
				decorators.getName(), returnType, parametersArray);
		factory.setDescriptor(cfgDesc);

		RustCFG rustCFG = factory.produce();
		currentCfg = rustCFG;
		variables = new LocalVariableTracker(rustCFG, cfgDesc);
		collectBorrowedVariables(ctx.block_with_inner_attrs(), parametersArray);

		Pair<Statement, Statement> block = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());
		currentCfg.getEntrypoints().add(storeBorrowedParameters(block.getLeft(), parametersArray));

		rustCFG.finalize(ctx);
		addEarlyReturns(rustCFG);

		return rustCFG;
	}

	@Override
	public CodeMember visitTrait_method_decl(Trait_method_declContext ctx) {
		RustFunctionDecoratorKeeper head = visitFn_head(ctx.fn_head());

		List<Parameter> parameters = new ArrayList<>();
		if (ctx.trait_method_param_list() != null)
			parameters = visitTrait_method_param_list(ctx.trait_method_param_list());
		Parameter[] parametersArray = parameters.toArray(new Parameter[0]);

		Type returnType = RustUnitType.getInstance();
		if (ctx.rtype() != null)
			returnType = new RustTypeVisitor(module, unit).visitRtype(ctx.rtype());

		boolean isInstance = false;
		if (parameters.size() > 0 && parameters.get(0) != null && parameters.get(0).getName().equals("self"))
			isInstance = true;

		CodeMemberDescriptor descriptor = new RustCodeMememberDescriptor(locationOf(ctx, filePath), unit, isInstance,
				head.getName(), returnType, head.isUnsafe(), parametersArray);

		// TODO Skipping where_clause?
		if (ctx.block_with_inner_attrs() != null) {
			// a default method, built as the methods of impl blocks
			RustCFG rustCFG = new RustCFG(descriptor, head.isUnsafe());
			currentCfg = rustCFG;
			variables = new LocalVariableTracker(rustCFG, descriptor);
			collectBorrowedVariables(ctx.block_with_inner_attrs(), parametersArray);

			Pair<Statement, Statement> body = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());
			currentCfg.getEntrypoints().add(storeBorrowedParameters(body.getLeft(), parametersArray));

			rustCFG.finalize(ctx);
			addEarlyReturns(rustCFG);

			return rustCFG;
		} else {
			return new AbstractCodeMember(descriptor);
		}
	}

	@Override
	public CodeMemberDescriptor visitForeign_fn_decl(Foreign_fn_declContext ctx) {
		// TODO: parse where_clause?

		RustFunctionDecoratorKeeper decorators = visitFn_head(ctx.fn_head());

		Type returnType = RustUnitType.getInstance();
		if (ctx.rtype() != null)
			returnType = new RustTypeVisitor(module, unit).visitRtype(ctx.rtype());

		if (returnType.isInMemoryType())
			returnType = new ReferenceType(returnType);

		List<RustParameter> parameters = new ArrayList<>();
		if (ctx.variadic_param_list() != null)
			parameters = visitVariadic_param_list(ctx.variadic_param_list());
		Parameter[] parametersArray = parameters.toArray(new Parameter[0]);

		CodeMemberDescriptor cfgDesc = new RustCodeMememberDescriptor(locationOf(ctx, filePath), unit, false,
				decorators.getName(), returnType, decorators.isUnsafe(), parametersArray);

		return cfgDesc;
	}

	@Override
	public RustFunctionDecoratorKeeper visitFn_head(Fn_headContext ctx) {

		// TODO the implementation of this object need to change in the future
		RustFunctionDecoratorKeeper decorators = new RustFunctionDecoratorKeeper();

		for (ParseTree child : ctx.children) {
			// TODO missing parsing of 'const'? 'unsafe'? extern_abi? 'fn' ident
			// ty_params?
			if (child.getText().equals("unsafe")) {
				decorators.setUnsafe(false);
			}

			if (child == ctx.ident()) {
				decorators.setName(ctx.ident().getText());
			}
		}

		return decorators;
	}

	@Override
	public RustParameter visitParam(ParamContext ctx) {
		Type type = visitParam_ty(ctx.param_ty());

		boolean mutability = false;
		String name = "_";
		if (ctx.pat().pat_no_mut() != null) {
			Pat_no_mutContext textTokens = ctx.pat().pat_no_mut();
			for (int i = 0; i < textTokens.getChildCount(); ++i) {
				if (textTokens.getChild(i).getText().equals("ref") || textTokens.getChild(i).getText().equals("&")) {
					if (textTokens.getChild(i + 1).getText().equals("mut")) {
						type = new RustReferenceType(type, true);
						i++;
					} else {
						type = new RustReferenceType(type, false);
					}
				} else {
					name = textTokens.getChild(i).getText();
					break;
				}
			}
		} else {
			mutability = true;
			name = ctx.pat().ident().getText();
		}

		return new RustParameter(locationOf(ctx, filePath), name, type, mutability);
	}

	@Override
	public Type visitParam_ty(Param_tyContext ctx) {
		if (ctx.ty_sum() == null)
			// a type implementing a trait (e.g., impl Shape or impl Fn(i32)
			// -> i32), as a type parameter: any type
			return Untyped.INSTANCE;
		return new RustTypeVisitor(module, unit).visitTy_sum(ctx.ty_sum());
	}

	@Override
	public List<RustParameter> visitParam_list(Param_listContext ctx) {
		List<RustParameter> parameters = new ArrayList<>();

		for (ParamContext pCtx : ctx.param())
			parameters.add(visitParam(pCtx));

		return parameters;
	}

	@Override
	public List<RustParameter> visitVariadic_param_list(Variadic_param_listContext ctx) {
		// TODO: not parsing the varaidic part: (',' '...')? ','?
		List<RustParameter> parameters = new ArrayList<>();

		for (ParamContext pCtx : ctx.param())
			parameters.add(visitParam(pCtx));

		return parameters;
	}

	@Override
	public Object visitVariadic_param_list_names_optional(Variadic_param_list_names_optionalContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RustParameter visitSelf_param(Self_paramContext ctx) {
		Type type = new RustTypeVisitor(module, unit).selfType();

		boolean mutability = false;
		if (ctx.getChild(0).getText().equals("&")) {
			// & Lifetime? mut? self: mut, if any, comes right before self
			// TODO Skipping Lifetime?
			if (ctx.getChild(ctx.getChildCount() - 2).getText().equals("mut"))
				mutability = true;

			type = new RustReferenceType(type, mutability);

			return new RustParameter(locationOf(ctx, filePath), "self", type, false);
		} else {
			if (ctx.getChild(0).getText().equals("mut"))
				mutability = true;

			return new RustParameter(locationOf(ctx, filePath), "self", type, mutability);
		}
	}

	@Override
	public List<RustParameter> visitMethod_param_list(Method_param_listContext ctx) {
		List<RustParameter> parameters = new ArrayList<>();

		if (ctx.self_param() != null) {
			parameters.add(visitSelf_param(ctx.self_param()));
		}

		for (ParamContext pCtx : ctx.param())
			parameters.add(visitParam(pCtx));

		return parameters;
	}

	@Override
	public Parameter visitTrait_method_param(Trait_method_paramContext ctx) {
		Type type = new RustTypeVisitor(module, unit).visitTy_sum(ctx.ty_sum());
		String name = visitRestricted_pat(ctx.restricted_pat());

		return new Parameter(locationOf(ctx, filePath), name, type);
	}

	@Override
	public String visitRestricted_pat(Restricted_patContext ctx) {
		// TODO Skipping first part of production
		return ctx.getText().equals("_") ? "_" : ctx.ident().getText();
	}

	@Override
	public List<Parameter> visitTrait_method_param_list(Trait_method_param_listContext ctx) {
		List<Parameter> parameters = new ArrayList<>();

		if (ctx.self_param() != null)
			parameters.add(visitSelf_param(ctx.self_param()));

		for (Trait_method_paramContext tmpCtx : ctx.trait_method_param())
			parameters.add(visitTrait_method_param(tmpCtx));

		return parameters;
	}

	@Override
	public Object visitType_decl(Type_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTuple_struct_field(Tuple_struct_fieldContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTuple_struct_field_list(Tuple_struct_field_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitUnion_decl(Union_declContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CodeMember visitTrait_item(Trait_itemContext ctx) {
		// trait_item
		// : attr* 'type' ident colon_bound? ty_default? ';'
		// | attr* 'const' ident ':' ty_sum const_default? ';'
		// | attr* trait_method_decl
		// | attr* item_macro_path '!' item_macro_tail

		// Currently taking into account only the third production
		// trait_method_decl and skipping attr*
		if (ctx.trait_method_decl() != null)
			return visitTrait_method_decl(ctx.trait_method_decl());

		return null;
	}

	@Override
	public Object visitTy_default(Ty_defaultContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitConst_default(Const_defaultContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<CFG> visitImpl_block(Impl_blockContext ctx) {
		// TODO Ignoring: 'unsafe'?, ty_params? where_clause?
		List<CFG> impls = new ArrayList<>();
		for (Impl_itemContext fdCtx : ctx.impl_item()) {
			CFG visitedCfg = visitImpl_item(fdCtx);
			// constants are added to the unit as globals
			if (visitedCfg != null)
				impls.add(visitedCfg);
		}

		return impls;
	}

	@Override
	public CFG visitImpl_item(Impl_itemContext ctx) {
		// TODO skipping attr* and visibility?
		return visitImpl_item_tail(ctx.impl_item_tail());
	}

	@Override
	public CFG visitImpl_item_tail(Impl_item_tailContext ctx) {
		if (ctx.method_decl() != null)
			return visitMethod_decl(ctx.method_decl());

		if (ctx.const_decl() != null)
			// declared with the globals of the program (see RustFrontend)
			return null;

		if (ctx.ty_sum() != null)
			// an associated type (e.g., type Output = P;), that is not
			// modeled: a path to it (e.g., Self::Output) denotes any type (see
			// RustTypeVisitor)
			return null;

		throw new UnsupportedOperationException("Macros in impl blocks are not supported: " + ctx.getText());
	}

	@Override
	public Statement visitAttr(AttrContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitInner_attr(Inner_attrContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<Expression> visitTt(TtContext ctx) {
		if (ctx.tt_delimited() != null)
			return visitTt_delimited(ctx.tt_delimited());
		throw new UnsupportedOperationException("Parsing should not reach this location");
	}

	@Override
	public List<Expression> visitTt_delimited(Tt_delimitedContext ctx) {
		if (ctx.tt_parens() != null)
			return visitTt_parens(ctx.tt_parens());
		else if (ctx.tt_brackets() != null)
			return visitTt_brackets(ctx.tt_brackets());
		else
			return visitTt_block(ctx.tt_block());
	}

	/**
	 * Parses the arguments inside a tt block (e.g. a macro call) and returns
	 * them.
	 * 
	 * @param ctx the context to be used
	 * 
	 * @return a {@link List} of {@link Expression} that signifies the macro
	 *             parameters
	 */
	private List<Expression> ttParseArguments(ParserRuleContext ctx) {
		String context = ctx.getText();
		// TODO this split is wonky in the way it works. For instance, it can
		// split correctly some strings e.g. ("results = {}", a) but sot others
		// e.g. ("clicked at x={}, y={}.", x, y).
		String[] args = context.substring(1, context.length() - 1).split(",");

		List<Expression> expressions = new ArrayList<>();

		if (!(args[0].isBlank())) { // avoid <EOF>
			for (String macroArg : args) {
				RustLexer lexer = new RustLexer(CharStreams.fromString(macroArg));
				RustParser parser = new RustParser(new CommonTokenStream(lexer));

				// TODO It seems from the grammar that it could be any kind of
				// block here, but for now we are restricting ourselves to the
				// expression parsing
				ParseTree tree = parser.expr();
				Expression expr = visitExpr((ExprContext) tree);
				expressions.add(expr);
			}
		}

		return expressions;
	}

	@Override
	public List<Expression> visitTt_parens(Tt_parensContext ctx) {
		return ttParseArguments(ctx);
	}

	@Override
	public List<Expression> visitTt_brackets(Tt_bracketsContext ctx) {
		return ttParseArguments(ctx);
	}

	@Override
	public List<Expression> visitTt_block(Tt_blockContext ctx) {
		return ttParseArguments(ctx);
	}

	@Override
	public List<Expression> visitMacro_tail(Macro_tailContext ctx) {
		return visitTt_delimited(ctx.tt_delimited());
	}

	@Override
	public Expression visitPath(PathContext ctx) {
		Global declared = global(ctx);
		if (declared != null)
			// a constant or a static of a module (e.g., MAX or
			// geometry::ORIGIN)
			return new AccessGlobal(currentCfg, locationOf(ctx, filePath), declared.getContainer(), declared);

		if (ctx.path_parent() != null) {
			Expression child = visitPath_segment_no_super(ctx.path_segment_no_super());

			if (child instanceof RustVariableRef)
				return member(locationOf(ctx, filePath), container(ctx.path_parent()), child.toString());

			throw new UnsupportedOperationException(ctx.getText());
		}

		if (ctx.path_segment_no_super().ty_args() == null && !ctx.getChild(0).getText().equals("::")) {
			Pair<String, String> variant = module
					.resolveVariant(ctx.path_segment_no_super().simple_path_segment().getText());
			if (variant != null)
				// a variant imported by a use declaration (e.g., Red after
				// use Color::*;)
				return member(locationOf(ctx, filePath), RustEnumType.get(variant.getLeft()).getUnit(),
						variant.getRight());
		}

		return visitPath_segment_no_super(ctx.path_segment_no_super());
	}

	/**
	 * Yields the member of the given unit with the given name: a variant with
	 * no values of an enum (e.g., {@code Color::Red}), that is its value, or
	 * the access to any other member (e.g., {@code Shape::Rect} in
	 * {@code Shape::Rect(2, 3)}, or {@code Square::SIDES}, see
	 * {@link #accessGlobal(CodeLocation, Unit, String)}).
	 */
	private Expression member(CodeLocation location, Unit container, String name) {
		AccessGlobal access = accessGlobal(location, container, name);
		RustEnumType enumType = enumOf(access);
		if (enumType != null && enumType.getUnit().getVariant(name) instanceof RustEnumSimpleVariant)
			// a variant with no values (e.g., Color::Red)
			return new RustEnumLiteral(currentCfg, location, enumType, name, null);
		return access;
	}

	/**
	 * Yields the constant or the static of a module denoted by the given path,
	 * resolved in the module of the code, or {@code null} if the path denotes
	 * none (e.g., a local variable).
	 */
	private Global global(PathContext ctx) {
		if (ctx.path_segment_no_super().ty_args() != null)
			return null;

		List<String> segments = new ArrayList<>();
		if (ctx.path_parent() != null) {
			segments = segments(ctx.path_parent());
			if (segments == null)
				return null;
		} else if (ctx.getChild(0).getText().equals("::"))
			// a path from the crate root (in Rust 2015)
			segments.add("crate");

		segments.add(ctx.path_segment_no_super().simple_path_segment().getText());
		return module.resolveGlobal(segments);
	}

	/**
	 * Yields the unit denoted by the given path, resolved in the module of the
	 * code: a module, a struct, an enum or a trait (e.g., the container of
	 * {@code geometry::double} or {@code Point::new}). A path denoting no unit
	 * of the crate denotes a module or a type outside it (e.g.,
	 * {@code std::mem} in {@code std::mem::swap}, or {@code i32} in
	 * {@code i32::MAX}), named after the path (see
	 * {@link RustModule#externalPath(List)}). If a library models it (e.g.,
	 * {@code std::cmp}, or {@code i32}), it is the unit of the library (see
	 * {@link LibrarySpecificationProvider}), whose functions are resolved as
	 * the ones of the crate. Otherwise, it is a unit not in the program: a call
	 * to one of its functions is a call to code that is not in the program, and
	 * one of its constants is an unknown value.
	 */
	private Unit container(Path_parentContext ctx) {
		if (ctx.ty_sum() != null)
			return qualifiedContainer(ctx);

		List<String> segments = segments(ctx);
		String name = segments == null ? null : module.resolveUnit(segments);
		if (name == null && (segments == null || segments.equals(List.of("Self"))))
			// e.g., Self, that is, the unit of an impl block
			name = visitPath_parent(ctx).toString();

		Unit container = name == null ? null : program.getUnit(name);
		if (container != null)
			return container;
		if (segments == null || segments.equals(List.of("Self")))
			throw new IllegalAccessError("Unable to find unit: " + ctx.getText());

		String path = module.externalPath(segments);
		Unit library = program.getUnit(path);
		if (library == null)
			library = LibrarySpecificationProvider.importUnit(program, path);
		if (library != null)
			// a module or a type modeled by a library (e.g., std::cmp, or i32)
			return library;
		return new CodeUnit(locationOf(ctx, filePath), program, path);
	}

	/**
	 * Yields the access to the global of the given unit with the given name: a
	 * constant declared in the unit (e.g., {@code Square::SIDES}), or in a
	 * trait implemented by the unit, as the default value of the constant
	 * (where the access is then resolved), or else any other member of the unit
	 * (e.g., a variant of an enum, or a function).
	 * 
	 * @param location  the location of the access
	 * @param container the unit
	 * @param name      the name of the global
	 * 
	 * @return the access
	 */
	private AccessGlobal accessGlobal(CodeLocation location, Unit container, String name) {
		if (container.getGlobal(name) != null)
			return new AccessGlobal(currentCfg, location, container, container.getGlobal(name));
		if (container instanceof CompilationUnit)
			for (CompilationUnit ancestor : ((CompilationUnit) container).getImmediateAncestors())
				if (ancestor.getGlobal(name) != null)
					return new AccessGlobal(currentCfg, location, ancestor, ancestor.getGlobal(name));
		return new AccessGlobal(currentCfg, location, container, new Global(location, program, name, true));
	}

	/**
	 * Yields the enum of which the given access denotes a variant (e.g.,
	 * {@code Color::Red}, or {@code Shape::Rect} in {@code Shape::Rect(2, 3)}).
	 * 
	 * @param path the access
	 * 
	 * @return the enum, or {@code null} if {@code path} does not denote a
	 *             variant
	 */
	private static RustEnumType enumOf(Expression path) {
		if (!(path instanceof AccessGlobal) || !(((AccessGlobal) path).getContainer() instanceof RustEnumUnit))
			return null;
		AccessGlobal access = (AccessGlobal) path;
		RustEnumUnit unit = (RustEnumUnit) access.getContainer();
		if (unit.getVariant(access.getTarget().getName()) == null || !RustEnumType.has(unit.getName()))
			return null;
		return RustEnumType.get(unit.getName());
	}

	/**
	 * Yields the unit denoted by a qualified path (e.g., {@code <Square as
	 * Shape>} in {@code <Square as Shape>::base()}): the unit of the type,
	 * where the functions of the trait are resolved as the ones of the type
	 * (i.e., the ones of the implementation of the trait for the type, or the
	 * default ones of the trait), or the unit of the trait if the type has
	 * none.
	 */
	private Unit qualifiedContainer(Path_parentContext ctx) {
		Type type = new RustTypeVisitor(module, unit).visitTy_sum(ctx.ty_sum());
		if (type.isUnitType())
			return type.asUnitType().getUnit();

		if (ctx.as_trait() != null) {
			Type trait = new RustTypeVisitor(module, unit).visitTy_sum(ctx.as_trait().ty_sum());
			if (trait.isUnitType())
				return trait.asUnitType().getUnit();
		}
		throw new UnsupportedOperationException("Unsupported qualified path: " + ctx.getText());
	}

	/**
	 * Yields the segments of a path to a module or a type, or {@code null} if
	 * the path is not made of names (e.g., {@code <T as Trait>}).
	 */
	private static List<String> segments(Path_parentContext ctx) {
		List<String> segments = new ArrayList<>();
		if (ctx.path_parent() != null) {
			segments = segments(ctx.path_parent());
			if (segments == null)
				return null;
		} else if (ctx.getChild(0).getText().equals("::"))
			// a path from the crate root (in Rust 2015)
			segments.add("crate");

		if (ctx.path_segment() != null) {
			Path_segment_no_superContext segment = ctx.path_segment().path_segment_no_super();
			segments.add(segment == null ? "super" : segment.simple_path_segment().getText());
		} else if (ctx.getChild(0).getText().equals("self") || ctx.getChild(0).getText().equals("crate"))
			segments.add(ctx.getChild(0).getText());
		else
			return null;
		return segments;
	}

	@Override
	public Expression visitPath_parent(Path_parentContext ctx) {
		// the production "'<' ty_sum as_trait? '>'" is handled by
		// qualifiedContainer
		if (ctx.getChild(0).getText().equals("self")) {
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "self", false);
		} else if (ctx.path_parent() == null) {
			return visitPath_segment(ctx.path_segment());
		}

		Expression child = visitPath_segment(ctx.path_segment());
		Expression parent = visitPath_parent(ctx.path_parent());

		if (child instanceof RustVariableRef) {
			Global global = new Global(locationOf(ctx, filePath), program, child.toString(), true);
			// TODO check if the toString is enough or it need something else
			Unit unit = program.getUnit(parent.toString());
			return new AccessGlobal(currentCfg, locationOf(ctx, filePath), unit, global);
		}

		throw new UnsupportedOperationException(ctx.getText());
	}

	@Override
	public Object visitAs_trait(As_traitContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Expression visitPath_segment(Path_segmentContext ctx) {
		if (ctx.path_segment_no_super() != null)
			return visitPath_segment_no_super(ctx.path_segment_no_super());

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "super", false);
	}

	@Override
	public Expression visitPath_segment_no_super(Path_segment_no_superContext ctx) {
		// TODO: skipping ('::' ty_args)?
		return visitSimple_path_segment(ctx.simple_path_segment());
	}

	@Override
	public Expression visitSimple_path_segment(Simple_path_segmentContext ctx) {
		if (ctx.getChild(0).getText().equals("Self")) {
			// in an impl block, Self is the struct or enum (e.g., Self::new()
			// or Self { .. }), while in a trait it is any type implementing
			// it
			String self = unit instanceof RustTraitUnit ? "Self" : unit.getName();
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), self, false);
		}

		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.ident().getText(), false);
	}

	@Override
	public Object visitTy_path(Ty_pathContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitFor_lifetime(For_lifetimeContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_def_list(Lifetime_def_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_def(Lifetime_defContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_bound(Lifetime_boundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_main(Ty_path_mainContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_tail(Ty_path_tailContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_parent(Ty_path_parentContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_segment(Ty_path_segmentContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_path_segment_no_super(Ty_path_segment_no_superContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitWhere_clause(Where_clauseContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitWhere_bound_list(Where_bound_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitWhere_bound(Where_boundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitColon_bound(Colon_boundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitBound(BoundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitPrim_bound(Prim_boundContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Type visitTy(TyContext ctx) {
		return new RustTypeVisitor(module, unit).visitTy(ctx);
	}

	@Override
	public String visitMut_or_const(Mut_or_constContext ctx) {
		return ctx.getText().equals("mut") ? "mut" : "const";
	}

	@Override
	public Object visitExtern_abi(Extern_abiContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_args(Ty_argsContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_list(Lifetime_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_arg(Ty_argContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_arg_list(Ty_arg_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_params(Ty_paramsContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_param(Lifetime_paramContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_param_list(Lifetime_param_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_param(Ty_paramContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitTy_param_list(Ty_param_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RustPattern visitPat(PatContext ctx) {
		if (ctx.pat_no_mut() != null)
			return visitPat_no_mut(ctx.pat_no_mut());

		// 'mut' ident ('@' pat)?
		return new RustBindingPattern(locationOf(ctx, filePath), ctx.ident().getText(), true, false,
				ctx.pat() == null ? null : visitPat(ctx.pat()));
	}

	@Override
	public RustPattern visitPat_no_mut(Pat_no_mutContext ctx) {
		CodeLocation location = locationOf(ctx, filePath);

		if (ctx.pat_lit() != null)
			return visitPat_lit(ctx.pat_lit());

		if (!ctx.pat_range_end().isEmpty()) {
			// x..=y (x...y in the old syntax) or x..y, x.., or ..=y or ..y
			boolean hasStart = ctx.getChild(0) instanceof Pat_range_endContext;
			boolean hasEnd = ctx.getChild(ctx.getChildCount() - 1) instanceof Pat_range_endContext;
			RustPattern low = hasStart ? visitPat_range_end(ctx.pat_range_end(0)) : null;
			RustPattern high = hasEnd ? visitPat_range_end(ctx.pat_range_end(hasStart ? 1 : 0)) : null;
			if ((low == null || low instanceof RustLiteralPattern)
					&& (high == null || high instanceof RustLiteralPattern))
				return new RustRangePattern(location, (RustLiteralPattern) low, (RustLiteralPattern) high,
						ctx.getChild(hasStart ? 1 : 0).getText());
			// TODO the bounds are paths (e.g., constants)
			return new RustUnknownPattern(location, ctx.getText(), List.of());
		}

		if (ctx.ident() != null) {
			// 'ref'? ident ('@' pat)? | 'ref' 'mut' ident ('@' pat)?
			String name = ctx.ident().getText();
			boolean byReference = ctx.getChild(0).getText().equals("ref");
			boolean mutable = byReference && ctx.getChild(1).getText().equals("mut");
			RustPattern subPattern = ctx.pat() == null ? null : visitPat(ctx.pat());
			Pair<String, String> variant = byReference || subPattern != null ? null : module.resolveVariant(name);
			if (variant != null && RustEnumType.get(variant.getLeft()).getUnit()
					.getVariant(variant.getRight()) instanceof RustEnumSimpleVariant)
				// a variant with no values imported by a use declaration
				// (e.g., Red after use Color::*;), not a variable
				return new RustEnumVariantPattern(location, RustEnumType.get(variant.getLeft()), variant.getRight(),
						null, List.of());
			if (!byReference && subPattern == null && Character.isUpperCase(name.charAt(0)))
				// TODO the grammar parses a path made of a single identifier
				// (e.g., a constant, or a variant brought into scope like None)
				// as a variable: they are told apart by their case, as
				// variables are named in snake case, but the values matching
				// the path are unknown
				return new RustUnknownPattern(location, name, List.of());
			return new RustBindingPattern(location, name, mutable, byReference, subPattern);
		}

		if (ctx.path() != null)
			return pathPattern(ctx);

		switch (ctx.getChild(0).getText()) {
		case "_":
			return new RustWildcardPattern(location);
		case "(":
			if (ctx.pat_list_with_dots() == null)
				// the unit value
				return new RustTuplePattern(location, List.of());

			List<RustPattern> elements = visitPat_list_with_dots(ctx.pat_list_with_dots());
			if (ctx.pat_list_with_dots().pat_list_dots_tail() != null)
				// TODO the elements after '..' are the last ones of the tuple,
				// whose length is unknown here
				return new RustUnknownPattern(location, ctx.getText(), elements);
			// (p) is p, while (p,) is a tuple
			if (elements.size() == 1 && ctx.pat_list_with_dots().getChildCount() == 1)
				return elements.get(0);
			return new RustTuplePattern(location, elements);
		case "[":
			// TODO slice patterns
			return new RustUnknownPattern(location, ctx.getText(),
					ctx.pat_elt_list() == null ? List.of() : visitPat_elt_list(ctx.pat_elt_list()));
		case "&":
		case "&&":
			boolean mutable = ctx.getChild(1).getText().equals("mut");
			RustPattern pattern = new RustReferencePattern(location,
					mutable ? visitPat(ctx.pat()) : visitPat_no_mut(ctx.pat_no_mut()), mutable);
			// && p is & & p
			return ctx.getChild(0).getText().equals("&&") ? new RustReferencePattern(location, pattern, false)
					: pattern;
		case "box":
			// TODO boxes are unknown values (see RustBoxExpression)
			return new RustUnknownPattern(location, ctx.getText(), List.of(visitPat(ctx.pat())));
		default:
			throw new UnsupportedOperationException("Unsupported pattern: " + ctx.getText());
		}
	}

	/**
	 * Yields the full name of the struct, enum or trait denoted by the given
	 * path in the module of the code, or the last segment of the path if it
	 * denotes no type of the crate (e.g., a type of the crate root used in a
	 * module).
	 */
	private String typeName(List<String> segments) {
		String name = module.resolveType(segments);
		return name != null ? name : segments.get(segments.size() - 1);
	}

	/**
	 * Yields the pattern starting with a path: a variant of an enum (e.g.,
	 * {@code Color::Red}, {@code Color::RGB(r, g, b)} or {@code Message::Move {
	 * x, y }}, also by its name imported by a {@code use} declaration, e.g.,
	 * {@code RGB(r, g, b)} after {@code use Color::*;}), a struct (e.g.,
	 * {@code Point { x, y }}) or a macro.
	 * 
	 * @param ctx the pattern
	 * 
	 * @return the pattern
	 */
	private RustPattern pathPattern(Pat_no_mutContext ctx) {
		CodeLocation location = locationOf(ctx, filePath);
		if (ctx.macro_tail() != null)
			return new RustUnknownPattern(location, ctx.getText(), List.of());

		String[] segments = ctx.path().getText().split("::");
		String name = segments[segments.length - 1];
		String delimiter = ctx.getChildCount() > 1 ? ctx.getChild(1).getText() : "";

		// the patterns of the elements (path(...)) or of the fields
		// (path{...}), and whether some are omitted with '..'
		List<String> fields = null;
		List<RustPattern> patterns = new ArrayList<>();
		boolean rest = false;
		if (delimiter.equals("(") && ctx.pat_list_with_dots() != null) {
			patterns = visitPat_list_with_dots(ctx.pat_list_with_dots());
			rest = ctx.pat_list_with_dots().pat_list_dots_tail() != null;
		} else if (delimiter.equals("{")) {
			fields = new ArrayList<>();
			if (ctx.pat_fields() != null) {
				for (Pair<String, RustPattern> field : visitPat_fields(ctx.pat_fields())) {
					fields.add(field.getLeft());
					patterns.add(field.getRight());
				}
				rest = ctx.pat_fields().children.stream().anyMatch(c -> c.getText().equals(".."));
			}
		}

		String enumName = segments.length > 1 ? typeName(Arrays.asList(segments).subList(0, segments.length - 1))
				: null;
		String variantName = name;
		if (segments.length == 1) {
			// a variant imported by a use declaration (e.g., Circle(r) after
			// use Shape::*;)
			Pair<String, String> variant = module.resolveVariant(name);
			if (variant != null) {
				enumName = variant.getLeft();
				variantName = variant.getRight();
			}
		}
		if (enumName != null && RustEnumType.has(enumName)) {
			RustEnumType enumType = RustEnumType.get(enumName);
			if (!hasVariant(enumType, delimiter, variantName, fields, patterns.size(), rest))
				throw new UnsupportedOperationException("Use of undeclared struct field in " + ctx.getText());
			return new RustEnumVariantPattern(location, enumType, variantName, fields, patterns);
		}

		String structName = segments.length == 1 ? typeName(List.of(name))
				: module.resolveType(Arrays.asList(segments));
		if (fields != null && structName != null && RustStructType.has(structName))
			return new RustStructPattern(location, RustStructType.get(structName), fields, patterns);

		// TODO e.g., Some(x), or a tuple struct
		return new RustUnknownPattern(location, ctx.getText(), patterns);
	}

	/**
	 * Yields whether an enum has a variant matching a pattern.
	 * 
	 * @param enumType  the enum
	 * @param delimiter the delimiter after the path of the pattern: {@code (}
	 *                      for a tuple variant, <code>{</code> for a struct
	 *                      variant, nothing for a simple variant
	 * @param name      the name of the variant
	 * @param fields    the fields of a struct variant
	 * @param elements  the number of elements of a tuple variant
	 * @param rest      whether some elements or fields are omitted with
	 *                      {@code ..}
	 * 
	 * @return whether the enum has such variant
	 */
	private static boolean hasVariant(RustEnumType enumType, String delimiter, String name, List<String> fields,
			int elements, boolean rest) {
		RustEnumVariant variant = enumType.getUnit().getVariant(name);
		if (delimiter.equals("(") && variant instanceof RustTupleType) {
			int size = ((RustTupleType) variant).getTypes().size();
			return rest ? elements <= size : elements == size;
		} else if (delimiter.equals("{") && variant instanceof RustStructType) {
			Set<String> names = ((RustStructType) variant).getUnit().getInstanceGlobals(false).stream()
					.map(Global::getName).collect(Collectors.toSet());
			return names.containsAll(fields) && (rest || names.size() == fields.size());
		}
		return delimiter.isEmpty() && variant instanceof RustEnumSimpleVariant;
	}

	@Override
	public RustPattern visitPat_range_end(Pat_range_endContext ctx) {
		if (ctx.pat_lit() != null)
			return visitPat_lit(ctx.pat_lit());
		// TODO a path (e.g., a constant)
		return new RustUnknownPattern(locationOf(ctx, filePath), ctx.getText(), List.of());
	}

	@Override
	public RustLiteralPattern visitPat_lit(Pat_litContext ctx) {
		Expression literal = visitLit(ctx.lit());
		if (!(literal instanceof Literal<?>))
			throw new UnsupportedOperationException("Unsupported literal pattern: " + ctx.getText());
		return new RustLiteralPattern(locationOf(ctx, filePath), (Literal<?>) literal,
				ctx.getChild(0).getText().equals("-"));
	}

	@Override
	public List<RustPattern> visitPat_list(Pat_listContext ctx) {
		List<RustPattern> result = new ArrayList<>();
		for (PatContext pat : ctx.pat())
			result.add(visitPat(pat));
		return result;
	}

	@Override
	public List<RustPattern> visitPat_list_with_dots(Pat_list_with_dotsContext ctx) {
		List<RustPattern> result = new ArrayList<>();
		for (PatContext pat : ctx.pat())
			result.add(visitPat(pat));
		if (ctx.pat_list_dots_tail() != null)
			result.addAll(visitPat_list_dots_tail(ctx.pat_list_dots_tail()));
		return result;
	}

	@Override
	public List<RustPattern> visitPat_list_dots_tail(Pat_list_dots_tailContext ctx) {
		// the patterns after '..'
		return ctx.pat_list() == null ? new ArrayList<>() : visitPat_list(ctx.pat_list());
	}

	@Override
	public List<RustPattern> visitPat_elt_list(Pat_elt_listContext ctx) {
		List<RustPattern> result = new ArrayList<>();
		for (Pat_eltContext element : ctx.pat_elt())
			if (element.pat() != null)
				result.add(visitPat(element.pat()));
		return result;
	}

	@Override
	public List<Pair<String, RustPattern>> visitPat_fields(Pat_fieldsContext ctx) {
		List<Pair<String, RustPattern>> result = new ArrayList<>();
		for (Pat_fieldContext field : ctx.pat_field())
			result.add(visitPat_field(field));
		return result;
	}

	@Override
	public Pair<String, RustPattern> visitPat_field(Pat_fieldContext ctx) {
		String name = ctx.ident().getText();

		// ident ':' pat
		if (ctx.pat() != null)
			return Pair.of(name, visitPat(ctx.pat()));

		// 'box'? 'ref'? 'mut'? ident, binding the field to a variable with the
		// same name
		CodeLocation location = locationOf(ctx, filePath);
		Set<String> modifiers = ctx.children.subList(0, ctx.getChildCount() - 1).stream().map(ParseTree::getText)
				.collect(Collectors.toSet());
		RustPattern binding = new RustBindingPattern(location, name, modifiers.contains("mut"),
				modifiers.contains("ref"), null);
		if (modifiers.contains("box"))
			// TODO boxes are unknown values (see RustBoxExpression)
			return Pair.of(name, new RustUnknownPattern(location, ctx.getText(), List.of(binding)));
		return Pair.of(name, binding);
	}

	@Override
	public Expression visitExpr(ExprContext ctx) {
		return visitAssign_expr(ctx.assign_expr());
	}

	@Override
	public Expression visitExpr_no_struct(Expr_no_structContext ctx) {
		return visitAssign_expr_no_struct(ctx.assign_expr_no_struct());
	}

	@Override
	public List<Expression> visitExpr_list(Expr_listContext ctx) {
		List<Expression> exprs = new ArrayList<>();
		for (ExprContext exprCtx : ctx.expr())
			exprs.add(visitExpr(exprCtx));

		return exprs;
	}

	@Override
	public Pair<Statement, Statement> visitBlock(BlockContext ctx) {
		Map<String, String> outer = declareFunctions(ctx.stmt());
		enterScope(ctx);
		Statement entryStmt = null;
		Statement lastStmt = null;

		for (StmtContext stmt : ctx.stmt()) {
			Pair<Statement, Statement> currentStmt = visitStmt(stmt);

			if (lastStmt != null)
				currentCfg.addEdge(new SequentialEdge(lastStmt, currentStmt.getLeft()));
			else
				entryStmt = currentStmt.getLeft();

			lastStmt = currentStmt.getRight();
		}

		if (ctx.expr() != null) {
			Statement last = lastExpression(ctx, visitExpr(ctx.expr()));
			currentCfg.addNode(last);

			if (entryStmt == null)
				entryStmt = last;
			else
				currentCfg.addEdge(new SequentialEdge(lastStmt, last));
			lastStmt = last;
		}

		if (ctx.expr() == null && ctx.stmt().size() == 0) {
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			entryStmt = noOp;
			lastStmt = noOp;
		}

		localFunctions = outer;
		return exitScope(ctx, Pair.of(entryStmt, lastStmt));
	}

	@Override
	public Pair<Statement, Statement> visitBlock_with_inner_attrs(Block_with_inner_attrsContext ctx) {
		// TODO: skipping inner attributes for the moment
		Map<String, String> outer = declareFunctions(ctx.stmt());
		enterScope(ctx);
		Statement entryStmt = null;
		Statement lastStmt = null;

		for (StmtContext stmt : ctx.stmt()) {
			Pair<Statement, Statement> currentStmt = visitStmt(stmt);

			if (lastStmt != null)
				currentCfg.addEdge(new SequentialEdge(lastStmt, currentStmt.getLeft()));
			else
				entryStmt = currentStmt.getLeft();

			lastStmt = currentStmt.getRight();
		}

		if (ctx.expr() != null) {
			Statement last = lastExpression(ctx, visitExpr(ctx.expr()));
			currentCfg.addNode(last);

			if (entryStmt == null)
				entryStmt = last;
			else
				currentCfg.addEdge(new SequentialEdge(lastStmt, last));
			lastStmt = last;
		}

		if (ctx.expr() == null && ctx.stmt().size() == 0) {
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			entryStmt = noOp;
			lastStmt = noOp;
		}

		localFunctions = outer;
		return exitScope(ctx, Pair.of(entryStmt, lastStmt));
	}

	/**
	 * Yields the statement for the last expression of a block, that yields the
	 * value of the block: the value is returned if it is the value of the code
	 * member (see {@link #returnsValue(ParserRuleContext)}), otherwise the
	 * expression is just evaluated. A {@code return}, a {@code break} and a
	 * {@code continue} are kept as they are.
	 * 
	 * @param block the block
	 * @param expr  the last expression of the block
	 * 
	 * @return the statement for {@code expr}
	 */
	private Statement lastExpression(ParserRuleContext block, Expression expr) {
		if (expr instanceof RustReturnKeeper || expr.breaksControlFlow() || expr.continuesControlFlow()
				|| !returnsValue(block))
			return expr;
		return new RustReturnKeeper(currentCfg, locationOf(block, filePath), expr);
	}

	/**
	 * Yields whether the value of the given block is the value of the code
	 * member: the block is its body, or a branch of an {@code if}, a block or
	 * an {@code unsafe} block ending a block whose value is the value of the
	 * code member, or the body of an arm of a {@code match} doing so. The value
	 * of any other block (e.g., the body of a loop, or a block followed by
	 * other statements) is not used.
	 * 
	 * @param block the block
	 * 
	 * @return {@code true} if the value of {@code block} is returned
	 */
	private static boolean returnsValue(ParserRuleContext block) {
		if (isBody(block))
			return true;
		if (!(block.getParent() instanceof Blocky_exprContext))
			return false;

		Blocky_exprContext blocky = (Blocky_exprContext) block.getParent();
		String first = blocky.getStart().getText();
		if (blocky.loop_label() != null || first.equals("while") || first.equals("for") || first.equals("loop"))
			return false;
		return endsReturnedBlock(blocky);
	}

	/**
	 * Yields whether the value of the given block expression (e.g., an
	 * {@code if}) is the value of the code member: it is the last statement of
	 * a block whose value is returned (see
	 * {@link #returnsValue(ParserRuleContext)}), or the body of an arm of a
	 * {@code match} doing so.
	 * 
	 * @param blocky the block expression
	 * 
	 * @return {@code true} if the value of {@code blocky} is returned
	 */
	private static boolean endsReturnedBlock(Blocky_exprContext blocky) {
		ParserRuleContext parent = blocky.getParent();
		if (parent instanceof Match_armsContext) {
			while (parent instanceof Match_armsContext)
				parent = parent.getParent();
			return parent instanceof Blocky_exprContext && endsReturnedBlock((Blocky_exprContext) parent);
		}

		if (!(parent instanceof Stmt_tailContext))
			return false;
		ParserRuleContext stmt = parent.getParent();
		ParserRuleContext block = stmt.getParent();
		List<StmtContext> stmts;
		if (block instanceof BlockContext && ((BlockContext) block).expr() == null)
			stmts = ((BlockContext) block).stmt();
		else if (block instanceof Block_with_inner_attrsContext
				&& ((Block_with_inner_attrsContext) block).expr() == null)
			stmts = ((Block_with_inner_attrsContext) block).stmt();
		else
			// a block followed by the last expression of its block
			return false;
		return stmts.get(stmts.size() - 1) == stmt && returnsValue(block);
	}

	/**
	 * Yields whether the given block is the body of a code member.
	 *
	 * @param block the block
	 *
	 * @return {@code true} if {@code block} is the body of a function, a method
	 *             or a default method of a trait
	 */
	private static boolean isBody(ParserRuleContext block) {
		ParserRuleContext parent = block.getParent();
		return parent instanceof Fn_declContext || parent instanceof Method_declContext
				|| parent instanceof Trait_method_declContext;
	}

	/**
	 * Enters the scope of a block. The variables declared in the body of a code
	 * member are visible until its end instead: they are tracked in the root
	 * scope, that is never exited.
	 *
	 * @param block the block
	 */
	private void enterScope(ParserRuleContext block) {
		if (!isBody(block))
			variables.enterScope();
	}

	/**
	 * Exits the scope of a block, whose variables are forgotten after its last
	 * statement.
	 *
	 * @param block  the block
	 * @param result the first and the last statement of the block
	 *
	 * @return {@code result}
	 */
	private Pair<Statement, Statement> exitScope(ParserRuleContext block, Pair<Statement, Statement> result) {
		if (!isBody(block))
			variables.exitScope(result.getRight());
		return result;
	}

	/**
	 * Tracks a local variable in the innermost scope, from its declaration on.
	 * A variable with the name of one of an enclosing scope, shadowing it, is
	 * not tracked: the analysis does not tell them apart, and the variable of
	 * the enclosing scope is still visible when the inner scope ends.
	 *
	 * @param name        the name of the variable
	 * @param declaration the statement declaring the variable
	 */
	private void declare(String name, Statement declaration) {
		if (!variables.hasVariable(name) || variables.getLatestScope().containsKey(name))
			variables.addVariable(name, declaration, new Annotations());
	}

	/**
	 * Tracks the variables bound by a pattern in the innermost scope (see
	 * {@link #declare(String, Statement)}).
	 *
	 * @param pattern     the pattern
	 * @param declaration the statement binding the variables of the pattern
	 */
	private void declare(RustPattern pattern, Statement declaration) {
		for (String name : pattern.getBindings())
			declare(name, declaration);
	}

	/**
	 * Makes the variables declared inside a loop visible until its end at most:
	 * a {@code break} leaves their scopes without reaching the statements
	 * closing them.
	 *
	 * @param first the number of variables of the variable table before the
	 *                  loop was built
	 * @param exit  the statement following the loop
	 */
	private void forgetAtExit(int first, Statement exit) {
		CodeMemberDescriptor descriptor = currentCfg.getDescriptor();
		List<VariableTableEntry> declared = new ArrayList<>(
				descriptor.getVariables().subList(first, descriptor.getVariables().size()));
		for (VariableTableEntry variable : declared)
			if (variable.getScopeEnd() != exit)
				descriptor.addVariable(new VariableTableEntry(variable.getLocation(),
						descriptor.getVariables().size(), variable.getScopeStart(), exit, variable.getName()));
	}

	/**
	 * Makes the functions declared in a block visible, with their paths, in the
	 * whole block (also before their declarations, as in Rust).
	 * 
	 * @param stmts the statements of the block
	 * 
	 * @return the functions visible outside the block, to restore at its end
	 */
	private Map<String, String> declareFunctions(List<StmtContext> stmts) {
		Map<String, String> outer = localFunctions;
		for (StmtContext stmt : stmts) {
			Fn_declContext fn = nestedFunction(stmt);
			if (fn != null) {
				if (localFunctions == outer)
					localFunctions = new HashMap<>(outer);
				String name = fn.fn_head().ident().getText();
				localFunctions.put(name, path() + "::" + name);
			}
		}
		return outer;
	}

	/**
	 * Yields the function declared by the given statement, if any.
	 * 
	 * @param stmt the statement
	 * 
	 * @return the declaration of the function, or {@code null}
	 */
	private static Fn_declContext nestedFunction(StmtContext stmt) {
		if (stmt.item() == null || stmt.item().pub_item() == null)
			return null;
		return stmt.item().pub_item().fn_decl();
	}

	/**
	 * Yields the path of the code member being built, which prefixes the names
	 * of the functions declared in it: its name, qualified by its type or its
	 * trait for a method (e.g., {@code main}, {@code main::helper} or
	 * {@code Square::area}).
	 * 
	 * @return the path
	 */
	private String path() {
		String name = currentCfg.getDescriptor().getName();
		return unit == module.getUnit() ? name : unit.getName() + "::" + name;
	}

	/**
	 * Adds the function declared by the given statement to the unit of the
	 * module, named after its path (see {@link #declareFunctions(List)}). Two
	 * functions with the same signature declared in blocks of the same
	 * function, that have the same path, are not supported.
	 * 
	 * @param fn the declaration of the function
	 */
	private void visitNestedFunction(Fn_declContext fn) {
		RustCodeMemberVisitor visitor = new RustCodeMemberVisitor(module, module.getUnit());
		visitor.enclosing = path();
		visitor.localFunctions = localFunctions;
		CFG function = visitor.visitFn_decl(fn);
		if (!module.getUnit().addCodeMember(function))
			// e.g., a function declared in a block of a function, with the
			// same name of one declared in the function
			throw new UnsupportedOperationException(
					"Functions with the same signature declared in two blocks of the same function are not supported: "
							+ function.getDescriptor().getSignature());
	}

	@Override
	public Expression visitItem(ItemContext ctx) {
		// Note that this function is an extract of what can be found in
		// RustFrontend::visitItem but limited only to macro parsing.
		// This function is redefined here mainly to avoid co-dependence between
		// this class and the RustFrontend.

		if (ctx.item_macro_use() == null)
			throw new UnsupportedOperationException(
					"Only functions and macros can be declared in functions: " + ctx.getText());

		// Both macro definitions and calls are here
		// TODO parsing only calls for now
		return visitItem_macro_use(ctx.item_macro_use());
	}

	@Override
	public Pair<Statement, Statement> visitStmt(StmtContext ctx) {
		if (ctx.getText().equals(";")) {
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));

			currentCfg.addNode(noOp);

			return Pair.of(noOp, noOp);
		}

		Fn_declContext fn = nestedFunction(ctx);
		if (fn != null) {
			// a function declared in the code member, built apart
			visitNestedFunction(fn);
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);
			return Pair.of(noOp, noOp);
		}

		if (ctx.item() != null) {
			Expression expr = visitItem(ctx.item());
			currentCfg.addNode(expr);
			return Pair.of(expr, expr);
		} else
			return visitStmt_tail(ctx.stmt_tail());
	}

	@Override
	public Pair<Statement, Statement> visitStmt_tail(Stmt_tailContext ctx) {
		if (ctx.getChild(0) instanceof ExprContext) {
			Statement expr = visitExpr(ctx.expr());
			currentCfg.addNode(expr);
			return Pair.of(expr, expr);
		}

		// TODO figure out what to do here
		for (AttrContext attr : ctx.attr()) {
			break;
		}

		if (ctx.pat() != null) {
			RustPattern pattern = visitPat(ctx.pat());
			boolean variable = pattern instanceof RustBindingPattern && ((RustBindingPattern) pattern).isVariable();

			Type type = (ctx.ty() == null ? Untyped.INSTANCE : visitTy(ctx.ty()));

			// TODO do not take into account the attr part for now
			if (ctx.expr() != null) {
				Expression rhs = visitExpr(ctx.expr());
				if (!variable) {
					// a pattern (e.g., let (a, b) = t;): its variables are
					// bound
					// by destructuring the value
					RustDestructuringExpression destructuring = new RustDestructuringExpression(currentCfg,
							locationOf(ctx, filePath), rhs, pattern);
					currentCfg.addNode(destructuring);
					declare(pattern, destructuring);
					return Pair.of(destructuring, destructuring);
				}

				if (rhs instanceof RustArrayLiteral && type instanceof RustArrayType) {
					Type innerType = ((RustArrayType) type).getInnerType();
					((RustArrayLiteral) rhs).setInnerTypeCastTo(innerType);
				}

				if (type.equals(Untyped.INSTANCE) && !rhs.getStaticType().equals(Untyped.INSTANCE))
					type = rhs.getStaticType();

				RustBindingPattern binding = (RustBindingPattern) pattern;
				VariableRef var = new RustVariableRef(currentCfg, locationOf(ctx, filePath), binding.getName(),
						binding.isMutable(), type);

				RustLetAssignment assigment = new RustLetAssignment(currentCfg, locationOf(ctx, filePath), var, rhs);
				currentCfg.addNode(assigment);
				declare(binding.getName(), assigment);

				return Pair.of(assigment, assigment);
			}

			// TODO a declaration without initializer of a pattern other than
			// a variable
			String name = variable ? ((RustBindingPattern) pattern).getName() : pattern.toString();
			VariableRef var = new VariableRef(currentCfg, locationOf(ctx, filePath), name, type);
			currentCfg.addNode(var);
			declare(pattern, var);
			return Pair.of(var, var);
		}

		// TODO do not take into account the attr part for now
		return visitBlocky_expr(ctx.blocky_expr());
	}

	@Override
	public Pair<Statement, Statement> visitBlocky_expr(Blocky_exprContext ctx) {
		if (ctx.getChild(0) instanceof Block_with_inner_attrsContext && ctx.block_with_inner_attrs() != null)
			return visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

		Statement firstStmt = null;
		Statement lastStmt = null;

		String loop_label = null;
		if (ctx.loop_label() != null) {
			loop_label = visitLoop_label(ctx.loop_label());
		}

		if (ctx.children.get(0).getText().equals("if")) {
			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			// the variables bound by an if let are forgotten at the end of the
			// if, as they are bound by its guard also when it does not hold
			variables.enterScope();
			List<Expression> elseIfGuardList = new ArrayList<>();
			for (int i = 0; i < ctx.cond_or_pat().size(); ++i) {
				Cond_or_patContext copc = ctx.cond_or_pat().get(i);
				BlockContext thenBlock = ctx.block(i);

				Expression guard = visitCond_or_pat(copc);
				currentCfg.addNode(guard);
				if (guard instanceof RustDestructuringExpression)
					declare(((RustDestructuringExpression) guard).getPattern(), guard);

				Pair<Statement, Statement> trueBlock = visitBlock(thenBlock);

				currentCfg.addEdge(new TrueEdge(guard, trueBlock.getLeft()));
				currentCfg.addEdge(new SequentialEdge(trueBlock.getRight(), noOp));

				elseIfGuardList.add(guard);
			}

			for (int i = 0; i < elseIfGuardList.size() - 1; ++i) {
				currentCfg.addEdge(new FalseEdge(elseIfGuardList.get(i), elseIfGuardList.get(i + 1)));
			}

			if (ctx.children.get(ctx.children.size() - 2).getText().equals("else")) {
				BlockContext elseBlock = ctx.block().get(ctx.block().size() - 1);
				Pair<Statement, Statement> parsedElseBlock = visitBlock(elseBlock);

				currentCfg.addEdge(
						new FalseEdge(elseIfGuardList.get(elseIfGuardList.size() - 1), parsedElseBlock.getLeft()));

				currentCfg.addEdge(new SequentialEdge(parsedElseBlock.getRight(), noOp));

			} else {
				currentCfg.addEdge(new FalseEdge(elseIfGuardList.get(elseIfGuardList.size() - 1), noOp));
			}
			variables.exitScope(noOp);

			firstStmt = elseIfGuardList.get(0);
			lastStmt = noOp;
		} else if (ctx.children.get(0).getText().equals("match")) {
			// the variable holding the scrutinee and the ones bound by the arms
			// are forgotten at the end of the match, as the guard of an arm
			// binds its variables also when it does not hold
			variables.enterScope();
			Expression expression = visitExpr_no_struct(ctx.expr_no_struct());

			// the scrutinee is evaluated once: a variable is read by the guard
			// of each arm, any other expression is stored in a variable of its
			// own first
			RustVariableRef scrutinee;
			Statement scrutineeAssignment = null;
			if (expression instanceof RustVariableRef)
				scrutinee = (RustVariableRef) expression;
			else {
				scrutinee = new RustVariableRef(currentCfg, expression.getLocation(),
						"RUSTLISA_MATCH_" + scrutinees++, false);
				scrutineeAssignment = new RustLetAssignment(currentCfg, expression.getLocation(), scrutinee,
						expression);
				currentCfg.addNode(scrutineeAssignment);
				declare(scrutinee.getName(), scrutineeAssignment);
			}

			NoOp ending = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(ending);

			// TODO skipping expr_inner_attrs?
			if (ctx.match_arms() != null) {
				List<Triple<Pair<RustPattern, Expression>, Statement, Statement>> matchArms = visitMatch_arms(
						ctx.match_arms());

				List<Triple<Expression, Statement, Statement>> resolvedMatchArms = new LinkedList<>();
				for (Triple<Pair<RustPattern, Expression>, Statement, Statement> arm : matchArms) {
					RustPattern pattern = arm.getLeft().getLeft();
					Expression condition = arm.getLeft().getRight();
					CodeLocation location = pattern.getLocation();

					Expression guard;
					if (condition == null && pattern instanceof RustWildcardPattern)
						// '_': the arm is always taken, there is no guard (see
						// below)
						guard = new VariableRef(currentCfg, location, "_");
					else {
						// the scrutinee is destructured by the pattern of the
						// arm, binding its variables before the condition is
						// evaluated
						guard = new RustDestructuringExpression(currentCfg, location,
								new RustVariableRef(currentCfg, location, scrutinee.getName(), scrutinee.isMutable(),
										scrutinee.getStaticType()),
								pattern);
						if (condition != null)
							guard = new RustAndExpression(currentCfg, condition.getLocation(), guard, condition);
					}

					currentCfg.addNode(guard);
					declare(pattern, guard);
					resolvedMatchArms.add(Triple.of(guard, arm.getMiddle(), arm.getRight()));
				}

				// Connect all (except the last one) nodes to the right side of
				// the arm and to one another
				for (int i = 0; i < resolvedMatchArms.size() - 1; ++i) {
					Triple<Expression, Statement, Statement> currentArm = resolvedMatchArms.get(i);

					// a pattern matching any value (with no condition) always
					// takes its arm
					boolean irrefutable = isIrrefutable(currentArm.getLeft());
					currentCfg.addEdge(irrefutable ? new SequentialEdge(currentArm.getLeft(), currentArm.getMiddle())
							: new TrueEdge(currentArm.getLeft(), currentArm.getMiddle()));

					if (irrefutable || isCatchAll(currentArm.getLeft())) {
						// Since we found a catch-all, we remove all the
						// remaining dangling arms
						for (Triple<Expression, Statement, Statement> danglingArm : resolvedMatchArms.subList(i + 1,
								resolvedMatchArms.size())) {

							currentCfg.getNodeList().removeNode(danglingArm.getLeft());

							// Remove all node starting from the
							// danglingArm.getMiddle()
							removeFrom(danglingArm.getMiddle());
						}

						resolvedMatchArms = resolvedMatchArms.subList(0, i + 1);
						break;
					}

					currentCfg.addEdge(new FalseEdge(currentArm.getLeft(), resolvedMatchArms.get(i + 1).getLeft()));
				}

				// Connect last node
				Expression lastGuard = resolvedMatchArms.get(resolvedMatchArms.size() - 1).getLeft();
				Statement lastMiddle = resolvedMatchArms.get(resolvedMatchArms.size() - 1).getMiddle();
				boolean hasOnlyOneCatchAllArm = false;
				if (lastGuard instanceof VariableRef && ((VariableRef) lastGuard).getName().equals("_")) {
					// If the last element is a catch-all, we can directly skip
					// it and simplify the graph
					List<Edge> connectingEdges = new ArrayList<>(currentCfg.getIngoingEdges(lastGuard));

					if (connectingEdges.size() == 0)
						hasOnlyOneCatchAllArm = true;

					List<Pair<Statement, Edge>> sources = new ArrayList<>();
					for (Edge edge : connectingEdges)
						sources.add(Pair.of(edge.getSource(), edge));

					for (Pair<Statement, Edge> sourcePair : sources) {
						Statement source = sourcePair.getLeft();
						Edge edge = sourcePair.getRight();
						Edge newEdge = edge.newInstance(source, lastMiddle);

						currentCfg.addEdge(newEdge);
					}

					currentCfg.getNodeList().removeNode(lastGuard);

				} else if (isIrrefutable(lastGuard))
					// the pattern matches any value: the arm is always taken
					currentCfg.addEdge(new SequentialEdge(lastGuard, lastMiddle));
				else
					// Otherwise, the arm is taken when the other ones are not,
					// as a match is exhaustive (the program compiles): the
					// value matches its pattern (e.g., B in match c { A => 1,
					// B => 2 }, where c is not refined to B on the false edge
					// of A when it is A or B), also when it has a guard, as
					// the arms with no guards before it match any value. The
					// pattern still refines the value in the arm
					currentCfg.addEdge(new TrueEdge(lastGuard, lastMiddle));
				// Connect all the end of the block to the noOp
				for (Triple<Expression, Statement, Statement> arm : resolvedMatchArms)
					currentCfg.addEdge(new SequentialEdge(arm.getRight(), ending));

				firstStmt = hasOnlyOneCatchAllArm ? resolvedMatchArms.get(0).getMiddle()
						: resolvedMatchArms.get(0).getLeft();
				lastStmt = ending;

				if (scrutineeAssignment != null) {
					currentCfg.addEdge(new SequentialEdge(scrutineeAssignment, firstStmt));
					firstStmt = scrutineeAssignment;
				}

			} else if (scrutineeAssignment != null) {
				firstStmt = scrutineeAssignment;
				lastStmt = scrutineeAssignment;
			} else {
				currentCfg.addNode(expression);
				firstStmt = expression;
				lastStmt = expression;
			}
			variables.exitScope(lastStmt);
		} else if ((loop_label == null && ctx.children.get(0).getText().equals("loop"))
				|| ctx.children.get(1).getText().equals("loop")) {
			int declared = currentCfg.getDescriptor().getVariables().size();
			loops.push(new ControlFlowTracker());
			Pair<Statement, Statement> stmt = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

			RustBoolean guard = new RustBoolean(currentCfg, locationOf(ctx, filePath), true);
			currentCfg.addNode(guard);
			currentCfg.addLoopCondition(guard);

			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			// the guard is always true: a loop is exited only through a break,
			// hence the statements following it are unreachable if it has none
			currentCfg.addEdge(new TrueEdge(guard, stmt.getLeft()));
			currentCfg.addEdge(new SequentialEdge(stmt.getRight(), guard));
			exitLoop(guard, noOp, guard, loop_label);
			forgetAtExit(declared, noOp);

			firstStmt = guard;
			lastStmt = noOp;

		} else if ((loop_label == null && ctx.children.get(0).getText().equals("while"))
				|| ctx.children.get(1).getText().equals("while")) {
			// the variables bound by a while let are forgotten at the end of
			// the loop
			int declared = currentCfg.getDescriptor().getVariables().size();
			variables.enterScope();
			Expression guard = visitCond_or_pat(ctx.cond_or_pat(0));
			currentCfg.addNode(guard);
			currentCfg.addLoopCondition(guard);
			if (guard instanceof RustDestructuringExpression)
				declare(((RustDestructuringExpression) guard).getPattern(), guard);

			loops.push(new ControlFlowTracker());
			Pair<Statement, Statement> body = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

			NoOp noOp = new NoOp(currentCfg, locationOf(ctx, filePath));
			currentCfg.addNode(noOp);

			firstStmt = guard;
			currentCfg.addEdge(new TrueEdge(guard, body.getLeft()));
			currentCfg.addEdge(new FalseEdge(guard, noOp));
			currentCfg.addEdge(new SequentialEdge(body.getRight(), guard));
			exitLoop(guard, noOp, guard, loop_label);
			variables.exitScope(noOp);
			forgetAtExit(declared, noOp);
			lastStmt = noOp;

		} else if ((loop_label == null && ctx.children.get(0).getText().equals("for"))
				|| ctx.children.get(1).getText().equals("for")) {

			// for pat in iterable { body } is compiled as
			// let iterator = iterable;
			// let pat = iterator.next();
			// while pat != None { body; pat = iterator.next(); }
			// where each loop has its own iterator variable, and each
			// expression is a distinct node located at the token it comes
			// from: the pattern, the iterable, 'in' (for the call to next()
			// at the end of each iteration) and 'for' (for the guard)

			// the elements are bound to the variable of the pattern, if it is
			// just a variable, or to a variable of their own, that is
			// destructured by the pattern at the beginning of each iteration
			// (if the pattern binds some variable), at its first token
			RustPattern pattern = visitPat(ctx.pat());
			boolean variable = pattern instanceof RustBindingPattern && ((RustBindingPattern) pattern).isVariable();
			boolean destructure = !variable && !pattern.getBindings().isEmpty();
			Token patStart = ctx.pat().getStart();
			CodeLocation patStartLocation = new SourceCodeLocation(filePath, patStart.getLine(),
					patStart.getCharPositionInLine());
			String iterator = "RUSTLISA_FRESH_" + iterators++;
			String name = variable ? ((RustBindingPattern) pattern).getName() : "RUSTLISA_FRESH_" + iterators++;

			CodeLocation forLocation = locationOf(ctx, filePath);
			CodeLocation patLocation = locationOf(ctx.pat(), filePath);
			CodeLocation iterableLocation = locationOf(ctx.expr_no_struct(), filePath);
			TerminalNode in = ctx.children.stream()
					.filter(c -> c instanceof TerminalNode && c.getText().equals("in"))
					.map(TerminalNode.class::cast)
					.findFirst()
					.get();
			CodeLocation inLocation = new SourceCodeLocation(filePath, getLine(in), getCol(in));

			Expression range = visitExpr_no_struct(ctx.expr_no_struct());
			// the iterator and the variables bound by the pattern are forgotten
			// at the end of the loop
			int declared = currentCfg.getDescriptor().getVariables().size();
			variables.enterScope();
			loops.push(new ControlFlowTracker());
			Pair<Statement, Statement> body = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

			Expression freshAssignment = new RustLetAssignment(currentCfg, iterableLocation,
					new RustVariableRef(currentCfg, iterableLocation, iterator, false), range);
			currentCfg.addNode(freshAssignment);

			// TODO Keep in mind that next() returns a std::ops::Option which
			// is Some(n) if n is the next element of the sequence and None
			// otherwise.
			Expression forVarAssignment = new RustLetAssignment(currentCfg, patLocation,
					new RustVariableRef(currentCfg, patLocation, name, true),
					nextOf(iterator, patLocation));
			currentCfg.addNode(forVarAssignment);
			currentCfg.addEdge(new SequentialEdge(freshAssignment, forVarAssignment));
			declare(iterator, freshAssignment);
			declare(name, forVarAssignment);

			// TODO NullLiteral here is to represent the None type, change this
			// in the future
			Expression guard = new RustNotEqualExpression(currentCfg, forLocation,
					new RustVariableRef(currentCfg, forLocation, name, true),
					new NullLiteral(currentCfg, forLocation));
			currentCfg.addNode(guard);
			currentCfg.addLoopCondition(guard);

			currentCfg.addEdge(new SequentialEdge(forVarAssignment, guard));

			NoOp noOp = new NoOp(currentCfg, forLocation);
			currentCfg.addNode(noOp);

			if (!destructure)
				currentCfg.addEdge(new TrueEdge(guard, body.getLeft()));
			else {
				Expression destructuring = new RustDestructuringExpression(currentCfg, patStartLocation,
						new RustVariableRef(currentCfg, patStartLocation, name, true), pattern);
				currentCfg.addNode(destructuring);
				currentCfg.addEdge(new TrueEdge(guard, destructuring));
				currentCfg.addEdge(new SequentialEdge(destructuring, body.getLeft()));
				declare(pattern, destructuring);
			}
			currentCfg.addEdge(new FalseEdge(guard, noOp));

			Expression increment = new RustAssignment(currentCfg, inLocation,
					new RustVariableRef(currentCfg, inLocation, name, true), Untyped.INSTANCE,
					nextOf(iterator, inLocation));
			currentCfg.addNode(increment);

			currentCfg.addEdge(new SequentialEdge(body.getRight(), increment));
			currentCfg.addEdge(new SequentialEdge(increment, guard));
			exitLoop(guard, noOp, increment, loop_label);
			variables.exitScope(noOp);
			forgetAtExit(declared, noOp);

			firstStmt = freshAssignment;
			lastStmt = noOp;
		} else if (ctx.children.get(0).getText().equals("unsafe")) {
			RustUnsafeEnterStatement enter = new RustUnsafeEnterStatement(currentCfg, locationOf(ctx, filePath));

			Pair<Statement, Statement> body = visitBlock_with_inner_attrs(ctx.block_with_inner_attrs());

			currentCfg.addNode(enter);
			currentCfg.addEdge(new SequentialEdge(enter, body.getLeft()));

			firstStmt = enter;

			// In case of return expression as a last statement inside an unsafe
			// block, we do not consider a "unsafe exit" block
			if (body.getRight() instanceof RustReturnKeeper) {
				RustReturnKeeper oldReturn = (RustReturnKeeper) body.getRight();
				RustReturnKeeper newReturn = new RustReturnKeeper(currentCfg, locationOf(ctx, filePath),
						oldReturn.getSubExpression());

				currentCfg.addNode(newReturn);

				Collection<Edge> edges = currentCfg.getIngoingEdges(oldReturn);
				for (Edge e : edges) {
					currentCfg.getNodeList().removeEdge(e);
					Edge newEdge = e.newInstance(e.getSource(), newReturn);
					currentCfg.addEdge(newEdge);
				}

				lastStmt = body.getRight();
			} else {
				RustUnsafeExitStatement exit = new RustUnsafeExitStatement(currentCfg, locationOf(ctx, filePath),
						enter);
				currentCfg.addNode(exit);

				currentCfg.addEdge(new SequentialEdge(body.getRight(), exit));
				lastStmt = exit;
			}
		}

		return Pair.of(firstStmt, lastStmt);
	}

	@Override
	public Expression visitCond_or_pat(Cond_or_patContext ctx) {
		if (ctx.getChild(0).getText().equals("let")) {
			RustPattern pattern = visitPat(ctx.pat());
			Expression expr = visitExpr(ctx.expr());

			return new RustDestructuringExpression(currentCfg, locationOf(ctx, filePath), expr, pattern);
		}

		return visitExpr_no_struct(ctx.expr_no_struct());
	}

	@Override
	public String visitLoop_label(Loop_labelContext ctx) {
		return ctx.Lifetime().getText();
	}

	@Override
	public List<Triple<Pair<RustPattern, Expression>, Statement, Statement>> visitMatch_arms(Match_armsContext ctx) {

		// A list of: the pattern and the condition (if any), body.getLeft and
		// body.getRight
		List<Triple<Pair<RustPattern, Expression>, Statement, Statement>> match = new ArrayList<>();

		Pair<RustPattern, Expression> guard = visitMatch_arm_intro(ctx.match_arm_intro());

		if (ctx.blocky_expr() != null) {
			Pair<Statement, Statement> body = visitBlocky_expr(ctx.blocky_expr());
			match.add(Triple.of(guard, body.getLeft(), body.getRight()));
		} else {
			Expression expr = visitExpr(ctx.expr());
			currentCfg.addNode(expr);
			match.add(Triple.of(guard, expr, expr));
		}

		if (ctx.match_arms() != null)
			match.addAll(visitMatch_arms(ctx.match_arms()));

		return match;
	}

	@Override
	public Pair<RustPattern, Expression> visitMatch_arm_intro(Match_arm_introContext ctx) {
		RustPattern pattern = visitMatch_pat(ctx.match_pat());
		Expression condition = ctx.match_if_clause() == null ? null : visitMatch_if_clause(ctx.match_if_clause());
		return Pair.of(pattern, condition);
	}

	@Override
	public RustPattern visitMatch_pat(Match_patContext ctx) {
		// match_pat '|' pat: the alternatives are collected from right to
		// left
		List<RustPattern> alternatives = new ArrayList<>();
		Match_patContext current = ctx;
		while (current.match_pat() != null) {
			alternatives.add(0, visitPat(current.pat()));
			current = current.match_pat();
		}
		alternatives.add(0, visitPat(current.pat()));

		if (alternatives.size() == 1)
			return alternatives.get(0);
		return new RustOrPattern(locationOf(ctx, filePath), alternatives);
	}

	@Override
	public Expression visitMatch_if_clause(Match_if_clauseContext ctx) {
		return visitExpr(ctx.expr());
	}

	@Override
	public Pair<Statement, Statement> visitExpr_attrs(Expr_attrsContext ctx) {
		Statement first = null;
		Statement previous = null;

		for (AttrContext attr : ctx.attr()) {
			Statement stmtAttr = visitAttr(attr);
			currentCfg.addNode(stmtAttr);

			if (first == null) {
				first = stmtAttr;
				previous = stmtAttr;
			} else {
				currentCfg.addEdge(new SequentialEdge(previous, stmtAttr));
				previous = stmtAttr;
			}
		}

		return Pair.of(first, previous);
	}

	@Override
	public Object visitExpr_inner_attrs(Expr_inner_attrsContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Expression visitPrim_expr(Prim_exprContext ctx) {
		if (ctx.prim_expr_no_struct() == null) {
			// TODO skipping expr_inner_attrs? part
			Expression path = visitPath(ctx.path());
			RustEnumType enumType = enumOf(path);
			if (enumType != null && ctx.fields() != null) {
				// a variant with fields (e.g., Shape::Named { w: 2, h: 3 })
				List<String> names = new ArrayList<>();
				List<Expression> values = new ArrayList<>();
				for (Pair<String, Expression> field : visitFields(ctx.fields())) {
					names.add(field.getLeft());
					values.add(field.getRight());
				}
				return new RustEnumLiteral(currentCfg, locationOf(ctx, filePath), enumType,
						((AccessGlobal) path).getTarget().getName(), names.toArray(new String[0]),
						values.toArray(new Expression[0]));
			}

			String name = path instanceof AccessGlobal ? path.toString() : typeName(List.of(path.toString()));
			// an unknown name is, e.g., a struct variant of an enum (whose
			// literals are not supported yet)
			boolean known = RustStructType.has(name);
			RustStructType structType = known ? RustStructType.get(name)
					: RustStructType.lookup(name, (CompilationUnit) (unit instanceof CompilationUnit ? unit
							: module.getRoot().getUnit()));

			if (ctx.fields() != null) {
				List<Pair<String, Expression>> fields = visitFields(ctx.fields());

				List<String> fieldNames = new ArrayList<>();
				List<Expression> fieldValues = new ArrayList<>();
				for (Pair<String, Expression> field : fields) {
					fieldNames.add(field.getLeft());
					fieldValues.add(field.getRight());
				}

				// the fields that are not given are copied from the base of
				// the update (e.g., S { x: 5, ..p } is S { x: 5, y: p.y }),
				// evaluated once for each of them
				Struct_update_baseContext base = ctx.fields().struct_update_base();
				if (base != null && known)
					for (Global field : structType.getUnit().getInstanceGlobals(false))
						if (!fieldNames.contains(field.getName())) {
							CodeLocation location = locationOf(base, filePath);
							fieldNames.add(field.getName());
							fieldValues.add(new RustAccessMemberExpression(currentCfg, location,
									visitStruct_update_base(base),
									new RustVariableRef(currentCfg, location, field.getName(), false)));
						}

				return new RustStructLiteral(currentCfg, locationOf(ctx, filePath), structType,
						fieldNames.toArray(new String[] {}), fieldValues.toArray(new Expression[] {}));

			} else // Still a struct parsing but with no fields inside
				return new RustStructLiteral(currentCfg, locationOf(ctx, filePath), structType, new String[] {},
						new Expression[] {});
		}

		return visitPrim_expr_no_struct(ctx.prim_expr_no_struct());
	}

	@Override
	public Expression visitPrim_expr_no_struct(Prim_expr_no_structContext ctx) {
		// TODO remaining production to parse:
		// | blocky_expr
		// | 'break' lifetime_or_expr?
		// | 'continue' Lifetime?

		if (ctx.closure_params() != null)
			// a closure (e.g., |k| k + 1) is not supported: it is not an
			// unknown value, as calling it may write the variables it
			// captures (e.g., c in || c += 1), while a call to code that is
			// not in the program writes none
			throw new UnsupportedOperationException(
					"Closures are not supported: " + ctx.getText() + " at " + locationOf(ctx, filePath));

		if (ctx.getChild(0).getText().equals("(")) {
			// TODO Ignoring expr_inner_attrs? part

			if (ctx.expr().size() > 0 && ctx.expr().get(0) != null) {
				Expression expr = visitExpr(ctx.expr(0));

				if (ctx.expr_list() != null) {
					List<Expression> exprs = visitExpr_list(ctx.expr_list());
					exprs.add(0, expr);

					return new RustTupleLiteral(
							currentCfg, locationOf(ctx, filePath), exprs.stream().map(e -> e.getStaticType())
									.collect(Collectors.toList()).toArray(new Type[0]),
							exprs.toArray(new Expression[0]));
				}

				return expr;
			}

			return new RustUnitLiteral(currentCfg, locationOf(ctx, filePath));
		} else if (ctx.getChild(0).getText().equals("[")) {
			// TODO Ignoring expr_inner_attrs? part

			if (ctx.expr_list() != null) {
				List<Expression> exprs = visitExpr_list(ctx.expr_list());
				RustArrayType type = new RustArrayType(exprs.get(0).getStaticType(), exprs.size());
				return new RustArrayLiteral(currentCfg, locationOf(ctx, filePath), type,
						exprs.toArray(new Expression[0]));

			} else if (!ctx.expr().isEmpty()) {
				// [element; length] (the list of expressions is empty, and
				// not null, in the empty array [])
				Expression element = visitExpr(ctx.expr(0));

				// TODO considering only integer literal here
				Integer length = null;
				try {
					length = integerValue(ctx.expr(1).getText()).intValue();
				} catch (NumberFormatException nfe) {
					return null;
				}
				Expression[] exprs = new Expression[length];
				Arrays.fill(exprs, element);

				RustArrayType type = new RustArrayType(element.getStaticType(), length);
				return new RustArrayLiteral(currentCfg, locationOf(ctx, filePath), type, exprs);
			}

			// the empty array [], whose elements have the type that Rust
			// infers from its use (e.g., the parameter of a function taking a
			// [i32; 0]), so that it can be assigned to any empty array
			return new RustArrayLiteral(currentCfg, locationOf(ctx, filePath),
					new RustArrayType(Untyped.INSTANCE, 0), new Expression[0]);

		} else if (ctx.getChild(0).getText().equals("self")) {
			return new RustVariableRef(currentCfg, locationOf(ctx, filePath), "self", false);
		} else if (ctx.getChild(0).getText().equals("return")) {
			Expression returnValue = new RustUnitLiteral(currentCfg, locationOf(ctx, filePath));
			if (ctx.expr(0) != null)
				returnValue = visitExpr(ctx.expr(0));

			return new RustReturnKeeper(currentCfg, locationOf(ctx, filePath), returnValue);
		} else if (ctx.getChild(0).getText().equals("break")) {
			Lifetime_or_exprContext target = ctx.lifetime_or_expr();
			// TODO break with a value, that is the value of a loop expression
			if (target != null && target.Lifetime() == null)
				throw new UnsupportedOperationException("Break with a value is not supported: " + ctx.getText());
			String label = target == null ? null : target.Lifetime().getText();
			return jump(new RustBreak(currentCfg, locationOf(ctx, filePath), label), label);
		} else if (ctx.getChild(0).getText().equals("continue")) {
			String label = ctx.Lifetime() == null ? null : ctx.Lifetime().getText();
			return jump(new RustContinue(currentCfg, locationOf(ctx, filePath), label), label);
		} else if (ctx.blocky_expr() != null) {
			// TODO watch out for expression and statements
			// return visitBlocky_expr(ctx.blocky_expr());
		} else if (ctx.lit() != null) {
			return visitLit(ctx.lit());
		} else {
			Expression path = visitPath(ctx.path());

			if (ctx.macro_tail() != null) {
				List<Expression> macroTail = visitMacro_tail(ctx.macro_tail());

				return new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC, null,
						path.toString() + "!", RustFrontend.EVALUATION_ORDER, callType(path.toString() + "!"),
						macroTail.toArray(new Expression[0]));
			}
			return path;
		}

		// Unreachable
		throw new UnsupportedOperationException(
				"Something went wrong during parsing in RustCodeMememberVisitor::visitPrim_expr_no_struct");
	}

	@Override
	public Expression visitLit(LitContext ctx) {
		if (ctx.getText().equals("true"))
			return new RustBoolean(currentCfg, locationOf(ctx, filePath), true);
		else if (ctx.getText().equals("false"))
			return new RustBoolean(currentCfg, locationOf(ctx, filePath), false);
		else if (ctx.BareIntLit() != null || ctx.FullIntLit() != null) {
			String suffix = integerSuffix(ctx.getText());
			return new RustInteger(currentCfg, locationOf(ctx, filePath), integerValue(ctx.getText()),
					suffix == null ? RustUnconstrainedInt.getInstance() : RustTypeVisitor.primitiveType(suffix));
		} else if (ctx.FloatLit() != null) {
			String suffix = floatSuffix(ctx.getText());
			return new RustFloat(currentCfg, locationOf(ctx, filePath), floatValue(ctx.getText()),
					suffix == null ? RustUnconstrainedFloat.getInstance() : RustTypeVisitor.primitiveType(suffix));
		} else if (ctx.ByteLit() != null)
			// b'a': the code of an ASCII character, of type u8
			return new RustInteger(currentCfg, locationOf(ctx, filePath), charValue(ctx.getText().substring(1)),
					RustU8Type.getInstance());
		else if (ctx.StringLit() != null) {
			return new RustString(currentCfg, locationOf(ctx, filePath), stringValue(ctx.StringLit().getText()));
		} else if (ctx.CharLit() != null) {
			return new RustChar(currentCfg, locationOf(ctx, filePath),
					charValue(ctx.CharLit().getText()));
		}

		// b"abc": a reference to an array of bytes (of type [u8; 3])
		List<Expression> bytes = new ArrayList<>();
		for (Pair<Integer, SourceCodeLocation> b : byteStringValue(ctx.ByteStringLit(), filePath))
			bytes.add(new RustInteger(currentCfg, b.getRight(), b.getLeft(), RustU8Type.getInstance()));
		RustArrayType type = new RustArrayType(RustU8Type.getInstance(), bytes.size());
		return new RustRefExpression(currentCfg, locationOf(ctx, filePath), locationOf(ctx, filePath),
				new RustArrayLiteral(currentCfg, locationOf(ctx, filePath), type, bytes.toArray(new Expression[0])),
				false);
	}

	@Override
	public Object visitClosure_params(Closure_paramsContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitClosure_param(Closure_paramContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitClosure_param_list(Closure_param_listContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitClosure_tail(Closure_tailContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Object visitLifetime_or_expr(Lifetime_or_exprContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<Pair<String, Expression>> visitFields(FieldsContext ctx) {
		// the base of an update is handled by the struct literal
		List<Pair<String, Expression>> fields = new ArrayList<>();
		for (FieldContext fctx : ctx.field())
			fields.add(visitField(fctx));

		return fields;
	}

	@Override
	public Expression visitStruct_update_base(Struct_update_baseContext ctx) {
		return visitExpr(ctx.expr());
	}

	@Override
	public Pair<String, Expression> visitField(FieldContext ctx) {
		if (ctx.field_name() != null) {
			return Pair.of(ctx.field_name().getText(), visitExpr(ctx.expr()));
		} else {
			Expression expr = visitIdent(ctx.ident());
			return Pair.of(expr.toString(), expr);
		}
	}

	@Override
	public Expression visitField_name(Field_nameContext ctx) {
		if (ctx.ident() != null)
			return visitIdent(ctx.ident());
		else
			return new RustInteger(currentCfg, locationOf(ctx, filePath), Integer.parseInt(ctx.getText()));
	}

	/**
	 * Yields whether the pattern of an arm of a {@code match} is {@code _},
	 * which the grammar parses as a variable.
	 * 
	 * @param pattern the pattern
	 * 
	 * @return whether the pattern is {@code _}
	 */
	private static boolean isCatchAll(Expression pattern) {
		return pattern instanceof VariableRef && ((VariableRef) pattern).getName().equals("_");
	}

	/**
	 * Yields whether the guard of an arm of a {@code match} destructures the
	 * scrutinee with a pattern matching any value.
	 * 
	 * @param guard the guard
	 * 
	 * @return whether the guard always holds
	 */
	private static boolean isIrrefutable(Expression guard) {
		return guard instanceof RustDestructuringExpression
				&& ((RustDestructuringExpression) guard).getPattern().isIrrefutable();
	}

	/**
	 * Registers a {@code break} or a {@code continue} in the innermost loop
	 * being built: its outgoing edge is set when the loop is built.
	 * 
	 * @param jump  the {@code break} or {@code continue}
	 * @param label the label of its loop, or {@code null} for the innermost one
	 * 
	 * @return {@code jump}
	 */
	private Expression jump(Expression jump, String label) {
		if (loops.isEmpty())
			throw new UnsupportedOperationException(jump + " outside of a loop at " + jump.getLocation());
		loops.peek().addModifier(jump, label);
		return jump;
	}

	/**
	 * Connects the {@code break}s and {@code continue}s of the innermost loop
	 * being built to its targets, once its edges are all in place. The ones
	 * with the label of an enclosing loop are moved to that loop.
	 * 
	 * @param condition      the condition of the loop
	 * @param breakTarget    the statement following the loop
	 * @param continueTarget the statement starting the next iteration
	 * @param label          the label of the loop, or {@code null}
	 */
	private void exitLoop(Statement condition, Statement breakTarget, Statement continueTarget, String label) {
		ControlFlowTracker tracker = loops.pop();
		tracker.endControlFlowOf(currentCfg.getNodeList(), condition, breakTarget, continueTarget, label);
		for (Pair<Statement, String> jump : tracker.getModifiers()) {
			if (loops.isEmpty())
				throw new UnsupportedOperationException(
						"No loop labeled " + jump.getRight() + " for " + jump.getLeft() + " at "
								+ jump.getLeft().getLocation());
			loops.peek().addModifier(jump.getLeft(), jump.getRight());
		}
	}

	/**
	 * Yields a call to {@code next()} on the iterator of a {@code for} loop.
	 * 
	 * @param iterator the name of the variable holding the iterator
	 * @param location the location of the call
	 * 
	 * @return the call
	 */
	private UnresolvedCall nextOf(String iterator, CodeLocation location) {
		return new RustNextCall(currentCfg, location, new RustVariableRef(currentCfg, location, iterator, false));
	}

	/**
	 * Yields an {@link Expression} which is the result of parsing the rule
	 * "post_expr[_no_struct] post_expr_tail".
	 * 
	 * @param ctx  the context used
	 * @param head the post_expr[_no_struct] part
	 * @param tail the post_expr_tail
	 * 
	 * @return the result of parsing the rule post_expr[_no_struct]
	 *             post_expr_tail
	 */
	private Expression postExprTailParser(ParserRuleContext ctx, Expression head, RustAccessResolverKeeper tail) {
		if (tail instanceof RustArrayAccessKeeper) {
			RustArrayAccessKeeper right = (RustArrayAccessKeeper) tail;
			return new RustArrayAccess(currentCfg, locationOf(ctx, filePath), head, right.getExpr());

		} else if (tail instanceof RustTupleAccessKeeper) {
			RustTupleAccessKeeper right = (RustTupleAccessKeeper) tail;

			return new RustTupleAccess(currentCfg, locationOf(ctx, filePath), head, right.getExpr());
		} else if (tail instanceof RustMethodKeeper) {
			RustMethodKeeper right = (RustMethodKeeper) tail;

			List<Expression> parameters = new ArrayList<>();
			parameters.add(head);
			parameters.addAll(right.getAccessParameter());

			// the receiver might be a value of a primitive type with such a
			// method (e.g., x.abs())
			LibrarySpecificationProvider.importClassesWithMethod(program, right.getMethodName());
			UnresolvedCall methodCall = new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.INSTANCE, "",
					right.getMethodName(), RustFrontend.EVALUATION_ORDER, Untyped.INSTANCE,
					parameters.toArray(new Expression[0]));
			return methodCall;

		} else if (tail instanceof RustAttributeAccessKeeper) {
			RustAttributeAccessKeeper right = (RustAttributeAccessKeeper) tail;
			return new RustAccessMemberExpression(currentCfg, locationOf(ctx, filePath), head, right.getExpr());
		} else {
			RustFunctionCallKeeper right = (RustFunctionCallKeeper) tail;

			RustEnumType enumType = enumOf(head);
			if (enumType != null) {
				// a variant with elements (e.g., Shape::Rect(2, 3))
				String variant = ((AccessGlobal) head).getTarget().getName();
				return new RustEnumLiteral(currentCfg, locationOf(ctx, filePath), enumType, variant, null,
						right.getParameters().toArray(new Expression[0]));
			}

			String receiverName = (head instanceof AccessGlobal ? ((AccessGlobal) head).getContainer().getName()
					: null);
			String targetName = (head instanceof AccessGlobal ? ((AccessGlobal) head).getTarget().getName()
					: head.toString());
			if (head instanceof RustVariableRef && variables.hasVariable(((RustVariableRef) head).getName()))
				// the value of a local variable called (e.g., f(x) in fn
				// apply<F: Fn(i32) -> i32>(f: F, x: i32), or a function
				// pointer), that shadows the functions with its name: a call
				// to code that is not in the program (see below)
				return new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC, "",
						((RustVariableRef) head).getName(), RustFrontend.EVALUATION_ORDER, Untyped.INSTANCE,
						right.getParameters().toArray(new Expression[0]));
			if (!(head instanceof AccessGlobal) && localFunctions.containsKey(targetName)) {
				// a function declared in a block enclosing the call
				receiverName = module.getUnit().getName();
				targetName = localFunctions.get(targetName);
			} else if (!(head instanceof AccessGlobal)) {
				// a function declared in the module, or imported by a use
				// declaration
				Pair<String, String> function = module.resolveFunction(targetName);
				if (function != null) {
					receiverName = function.getLeft();
					targetName = function.getRight();
				} else
					// a function the crate does not declare (e.g., drop of the
					// prelude, an extern function, or a function imported by a
					// glob import from outside the crate), or a value called
					// (e.g., a function pointer): a call to code that is not in
					// the program, qualified by no unit of the program (the
					// empty qualifier is omitted when printing the call), not
					// to a function of the crate with the same name
					return new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC, "",
							targetName, RustFrontend.EVALUATION_ORDER, callType(targetName),
							right.getParameters().toArray(new Expression[0]));
			}

			Expression[] parameters = right.getParameters().toArray(new Expression[0]);
			if (receiverName != null) {
				// a function imported from a module modeled by a library
				// (e.g., max after use std::cmp::max;)
				LibrarySpecificationProvider.importUnit(program, receiverName);
				return new RustUnresolvedStaticCall(currentCfg, locationOf(ctx, filePath), receiverName, targetName,
						RustFrontend.EVALUATION_ORDER, Untyped.INSTANCE, parameters);
			}
			return new UnresolvedCall(currentCfg, locationOf(ctx, filePath), CallType.STATIC, null, targetName,
					RustFrontend.EVALUATION_ORDER, callType(targetName), parameters);
		}
	}

	/**
	 * Yields the {@code ?} operator applied to the given operand (e.g.,
	 * {@code half(v)?}), recording it to add its early return once the code
	 * member is built.
	 */
	private Expression tryOperator(Post_expr_tailContext ctx, Expression operand) {
		RustTryExpression expr = new RustTryExpression(currentCfg, locationOf(ctx, filePath), operand);
		tries.add(expr);
		return expr;
	}

	/**
	 * Adds the early returns of the {@code ?} operators of the given cfg (see
	 * {@link RustTryExpression}): each statement containing one is protected by
	 * a catch block returning the residual (at the first {@code ?} of the
	 * statement), reached through an error edge. A return containing one has
	 * already been split by {@link RustCFG}, so that the residual is caught
	 * before returning (e.g., {@code return Some(half(v)? + 1)}).
	 * 
	 * @param cfg the cfg
	 */
	private void addEarlyReturns(CFG cfg) {
		Map<Statement, CodeLocation> statements = new LinkedHashMap<>();
		for (RustTryExpression expr : tries)
			if (cfg.containsNode(expr.getRootStatement()))
				statements.putIfAbsent(expr.getRootStatement(), expr.getLocation());
		tries.clear();

		Type type = RustTryExpression.getResidualType();
		for (Map.Entry<Statement, CodeLocation> entry : statements.entrySet()) {
			Statement statement = entry.getKey();
			CodeLocation location = entry.getValue();
			String name = "RUSTLISA_TRY_" + residuals++;
			VariableRef residual = new VariableRef(cfg, location, name, type);
			Return ret = new Return(cfg, location, new VariableRef(cfg, location, name, type));
			cfg.addNode(ret);

			ProtectedBlock body = new ProtectedBlock(statement, statement, new ArrayList<>(List.of(statement)));
			CatchBlock catchBlock = new CatchBlock(residual,
					new ProtectedBlock(ret, ret, new ArrayList<>(List.of(ret))),
					type);
			cfg.addEdge(new ErrorEdge(statement, ret, residual, body, type));
			cfg.getDescriptor()
					.addProtectionBlock(
							new ProtectionBlock(body, new ArrayList<>(List.of(catchBlock)), null, null, null));
		}
	}

	@Override
	public Expression visitPost_expr(Post_exprContext ctx) {
		if (ctx.prim_expr() != null)
			return visitPrim_expr(ctx.prim_expr());

		Expression head = visitPost_expr(ctx.post_expr());

		if (ctx.post_expr_tail().getChild(0).getText().equals("?"))
			return tryOperator(ctx.post_expr_tail(), head);

		RustAccessResolverKeeper tail = visitPost_expr_tail(ctx.post_expr_tail());

		return postExprTailParser(ctx, head, tail);

	}

	@Override
	public RustAccessResolverKeeper visitPost_expr_tail(Post_expr_tailContext ctx) {
		switch (ctx.getChild(0).getText()) {
		case "?":
			// see tryOperator
			throw new IllegalStateException("The ? operator is not an access: " + ctx.getText());
		case "[":
			return new RustArrayAccessKeeper(visitExpr(ctx.expr()));
		case ".":
			if (ctx.BareIntLit() != null) {
				Expression position = new RustInteger(currentCfg, locationOf(ctx, filePath),
						Integer.parseInt(ctx.BareIntLit().getText()));

				return new RustTupleAccessKeeper(position);
			}

			// TODO skipping ty_args?

			String ident = ctx.ident().getText();

			// Method call with parameters
			if (ctx.expr_list() != null) {
				List<Expression> parameters = visitExpr_list(ctx.expr_list());
				return new RustMethodKeeper(ident, parameters);

				// Method call without parameters
			} else if (ctx.getChild(2) != null && ctx.getChild(2).getText().equals("("))
				return new RustMethodKeeper(ident, new ArrayList<Expression>());

			// Attribute access
			else {
				RustVariableRef attributeName = new RustVariableRef(currentCfg, locationOf(ctx, filePath), ident,
						false);
				return new RustAttributeAccessKeeper(attributeName);
			}
		case "(":
			if (ctx.expr_list() != null)
				return new RustFunctionCallKeeper(visitExpr_list(ctx.expr_list()));
			return new RustFunctionCallKeeper(new ArrayList<Expression>());
		}
		// Unreachable
		return null;
	}

	@Override
	public Expression visitPre_expr(Pre_exprContext ctx) {
		// TODO Skipping every production: "in" etc. and expr_attrs pre_expr
		if (ctx.post_expr() != null)
			return visitPost_expr(ctx.post_expr());

		boolean mutable = false;
		if (ctx.getChild(1) != null && ctx.getChild(1).getText().equals("mut"))
			mutable = true;
		CodeLocation operator = operatorLocation(ctx);

		switch (ctx.children.get(0).getText()) {
		case "-":
			return new RustMinusExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()));
		case "!":
			return new RustNotExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()));
		case "&":
			return new RustRefExpression(currentCfg, locationOf(ctx, filePath), operator,
					visitPre_expr(ctx.pre_expr()), mutable);
		case "&&":
			return new RustDoubleRefExpression(currentCfg, locationOf(ctx, filePath), operator,
					visitPre_expr(ctx.pre_expr()), mutable);
		case "*":
			return new RustDerefExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()));
		case "box":
			return new RustBoxExpression(currentCfg, locationOf(ctx, filePath), visitPre_expr(ctx.pre_expr()));
		default:
			return null;
		}
	}

	@Override
	public Expression visitCast_expr(Cast_exprContext ctx) {
		if (ctx.pre_expr() != null)
			return visitPre_expr(ctx.pre_expr());

		Expression left = visitCast_expr(ctx.cast_expr());
		Type type = new RustTypeVisitor(module, unit).visitTy_sum(ctx.ty_sum());

		return new RustCastExpression(currentCfg, locationOf(ctx, filePath), type, left);
	}

	@Override
	public Expression visitMul_expr(Mul_exprContext ctx) {
		if (ctx.mul_expr() == null)
			return visitCast_expr(ctx.cast_expr());

		Expression left = visitMul_expr(ctx.mul_expr());
		Expression right = visitCast_expr(ctx.cast_expr());
		String symbol = ctx.children.get(1).getText();
		if (symbol.equals("*"))
			return new RustMulExpression(currentCfg, locationOf(ctx, filePath), left, right);
		else if (symbol.equals("/"))
			return new RustDivExpression(currentCfg, locationOf(ctx, filePath), left, right);
		else
			return new RustModExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitAdd_expr(Add_exprContext ctx) {
		if (ctx.add_expr() == null)
			return visitMul_expr(ctx.mul_expr());

		Expression left = visitAdd_expr(ctx.add_expr());
		Expression right = visitMul_expr(ctx.mul_expr());
		String symbol = ctx.children.get(1).getText();
		if (symbol.equals("+"))
			return new RustAddExpression(currentCfg, locationOf(ctx, filePath), left, right);
		else
			return new RustSubExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitShift_expr(Shift_exprContext ctx) {
		if (ctx.shift_expr() == null)
			return visitAdd_expr(ctx.add_expr());

		Expression left = visitShift_expr(ctx.shift_expr());
		Expression right = visitAdd_expr(ctx.add_expr());
		String symbol = ctx.children.get(1).getText();
		if (symbol.equals("<"))
			return new RustLeftShiftExpression(currentCfg, locationOf(ctx, filePath), left, right);
		else
			return new RustRightShiftExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_and_expr(Bit_and_exprContext ctx) {
		if (ctx.bit_and_expr() == null)
			return visitShift_expr(ctx.shift_expr());

		Expression left = visitBit_and_expr(ctx.bit_and_expr());
		Expression right = visitShift_expr(ctx.shift_expr());
		return new RustAndBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_xor_expr(Bit_xor_exprContext ctx) {
		if (ctx.bit_xor_expr() == null)
			return visitBit_and_expr(ctx.bit_and_expr());

		Expression left = visitBit_xor_expr(ctx.bit_xor_expr());
		Expression right = visitBit_and_expr(ctx.bit_and_expr());
		return new RustXorBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_or_expr(Bit_or_exprContext ctx) {
		if (ctx.bit_or_expr() == null)
			return visitBit_xor_expr(ctx.bit_xor_expr());

		Expression left = visitBit_or_expr(ctx.bit_or_expr());
		Expression right = visitBit_xor_expr(ctx.bit_xor_expr());
		return new RustOrBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitCmp_expr(Cmp_exprContext ctx) {
		Expression left = visitBit_or_expr(ctx.bit_or_expr(0));

		if (ctx.getChildCount() > 1) {
			Expression right = visitBit_or_expr(ctx.bit_or_expr(1));

			switch (ctx.getChild(1).getText()) {
			case "==":
				return new RustEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "!=":
				return new RustNotEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "<":
				return new RustLessExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "<=":
				return new RustLessEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case ">":
				// Since the greater equal sign is split in the g4 grammar, a
				// check is necessary
				if (ctx.getChild(ctx.getChildCount() - 2).getText().equals("="))
					return new RustGreaterEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);

				return new RustGreaterExpression(currentCfg, locationOf(ctx, filePath), left, right);
			}
		}

		return left;
	}

	@Override
	public Expression visitAnd_expr(And_exprContext ctx) {
		if (ctx.and_expr() == null)
			return visitCmp_expr(ctx.cmp_expr());

		Expression left = visitAnd_expr(ctx.and_expr());
		Expression right = visitCmp_expr(ctx.cmp_expr());
		return new RustAndExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitOr_expr(Or_exprContext ctx) {
		if (ctx.or_expr() == null)
			return visitAnd_expr(ctx.and_expr());

		Expression left = visitOr_expr(ctx.or_expr());
		Expression right = visitAnd_expr(ctx.and_expr());
		return new RustOrExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitRange_expr(Range_exprContext ctx) {
		CodeLocation location = locationOf(ctx, filePath);
		// no range (e.g., x)
		if (ctx.getChildCount() == 1 && ctx.or_expr().size() == 1)
			return visitOr_expr(ctx.or_expr(0));

		// TODO the ranges with no start (e.g., ..x, ..=x and ..) are not
		// iterators, they are only used as slicing indexes (e.g., &arr[..x])
		boolean hasStart = ctx.getChild(0) instanceof Or_exprContext;
		boolean inclusive = ctx.getChild(hasStart ? 1 : 0).getText().equals("..=");
		int bounds = ctx.or_expr().size();
		if (hasStart && bounds == 2) // x..y or x..=y
			return new RustRangeExpression(currentCfg, location, visitOr_expr(ctx.or_expr(0)),
					visitOr_expr(ctx.or_expr(1)), inclusive);
		else if (hasStart) // x..
			return new RustRangeFromExpression(currentCfg, location, visitOr_expr(ctx.or_expr(0)));
		else if (bounds == 1) // ..y or ..=y
			return new RustRangeToExpression(currentCfg, location, visitOr_expr(ctx.or_expr(0)),
					inclusive);
		else // ..
			return new RustRangeFullExpression(currentCfg, location);
	}

	@Override
	public Expression visitAssign_expr(Assign_exprContext ctx) {
		if (ctx.assign_expr() == null)
			return visitRange_expr(ctx.range_expr());

		Expression rangeExpr = visitRange_expr(ctx.range_expr());
		Expression right = visitAssign_expr(ctx.assign_expr());

		switch (ctx.getChild(1).getText()) {
		case "=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					right);
		case "*=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustMulExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "/=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustDivExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "%=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustModExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "+=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustAddExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "-=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustSubExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "<<=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustLeftShiftExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case ">": // catches only ">" which is separated in the g4 grammar
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustRightShiftExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "&=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustAndBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		case "^=":
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustXorBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		default: // operator "|="
			return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
					new RustOrBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
		}
	}

	@Override
	public Expression visitPost_expr_no_struct(Post_expr_no_structContext ctx) {
		if (ctx.prim_expr_no_struct() != null)
			return visitPrim_expr_no_struct(ctx.prim_expr_no_struct());

		Expression head = visitPost_expr_no_struct(ctx.post_expr_no_struct());

		if (ctx.post_expr_tail().getChild(0).getText().equals("?"))
			return tryOperator(ctx.post_expr_tail(), head);

		RustAccessResolverKeeper tail = visitPost_expr_tail(ctx.post_expr_tail());

		return postExprTailParser(ctx, head, tail);
	}

	/**
	 * Yields the location of the operator of a prefix expression (e.g., the
	 * {@code &} of {@code &5}), or {@code null} if it does not start with an
	 * operator.
	 */
	private CodeLocation operatorLocation(ParserRuleContext ctx) {
		if (!(ctx.getChild(0) instanceof TerminalNode))
			return null;
		TerminalNode operator = (TerminalNode) ctx.getChild(0);
		return new SourceCodeLocation(filePath, getLine(operator), getCol(operator));
	}

	@Override
	public Expression visitPre_expr_no_struct(Pre_expr_no_structContext ctx) {
		if (ctx.post_expr_no_struct() != null)
			return visitPost_expr_no_struct(ctx.post_expr_no_struct());

		Expression expr = visitPre_expr_no_struct(ctx.pre_expr_no_struct());

		if (ctx.expr_attrs() != null) {
			// TODO skipping expr_attrs pre_expr_no_struct production
		}

		boolean mutable = (ctx.getChild(1).getText().equals("mut") ? true : false);
		CodeLocation operator = operatorLocation(ctx);

		switch (ctx.getChild(0).getText()) {
		case "-":
			return new RustMinusExpression(currentCfg, locationOf(ctx, filePath), expr);
		case "!":
			return new RustNotExpression(currentCfg, locationOf(ctx, filePath), expr);
		case "&":
			return new RustRefExpression(currentCfg, locationOf(ctx, filePath), operator, expr, mutable);
		case "&&":
			return new RustDoubleRefExpression(currentCfg, locationOf(ctx, filePath), operator, expr, mutable);
		case "*":
			return new RustDerefExpression(currentCfg, locationOf(ctx, filePath), expr);
		case "box":
			return new RustBoxExpression(currentCfg, locationOf(ctx, filePath), expr);
		default:
			// Preceding cases are exhaustive
			throw new UnsupportedOperationException(
					"Something went wrong during parsing of RustCodeMemeberVisito::visitPre_expr_no_struct");
		}
	}

	@Override
	public Expression visitCast_expr_no_struct(Cast_expr_no_structContext ctx) {
		if (ctx.pre_expr_no_struct() != null)
			return visitPre_expr_no_struct(ctx.pre_expr_no_struct());

		Expression left = visitCast_expr_no_struct(ctx.cast_expr_no_struct());
		Type type = new RustTypeVisitor(module, unit).visitTy_sum(ctx.ty_sum());

		return new RustCastExpression(currentCfg, locationOf(ctx, filePath), type, left);
	}

	@Override
	public Expression visitMul_expr_no_struct(Mul_expr_no_structContext ctx) {
		if (ctx.mul_expr_no_struct() == null)
			return visitCast_expr_no_struct(ctx.cast_expr_no_struct());

		if (ctx.getChild(1).getText().equals("*")) {
			Expression left = visitMul_expr_no_struct(ctx.mul_expr_no_struct());
			Expression right = visitCast_expr_no_struct(ctx.cast_expr_no_struct());

			return new RustMulExpression(currentCfg, locationOf(ctx, filePath), left, right);
		} else if (ctx.getChild(1).getText().equals("/")) {
			Expression left = visitMul_expr_no_struct(ctx.mul_expr_no_struct());
			Expression right = visitCast_expr_no_struct(ctx.cast_expr_no_struct());

			return new RustDivExpression(currentCfg, locationOf(ctx, filePath), left, right);
		} else {
			Expression left = visitMul_expr_no_struct(ctx.mul_expr_no_struct());
			Expression right = visitCast_expr_no_struct(ctx.cast_expr_no_struct());

			return new RustModExpression(currentCfg, locationOf(ctx, filePath), left, right);
		}
	}

	@Override
	public Expression visitAdd_expr_no_struct(Add_expr_no_structContext ctx) {
		if (ctx.add_expr_no_struct() == null)
			return visitMul_expr_no_struct(ctx.mul_expr_no_struct());

		if (ctx.getChild(1).getText().equals("+")) {
			Expression left = visitAdd_expr_no_struct(ctx.add_expr_no_struct());
			Expression right = visitMul_expr_no_struct(ctx.mul_expr_no_struct());

			return new RustAddExpression(currentCfg, locationOf(ctx, filePath), left, right);
		} else {
			Expression left = visitAdd_expr_no_struct(ctx.add_expr_no_struct());
			Expression right = visitMul_expr_no_struct(ctx.mul_expr_no_struct());

			return new RustSubExpression(currentCfg, locationOf(ctx, filePath), left, right);
		}
	}

	@Override
	public Expression visitShift_expr_no_struct(Shift_expr_no_structContext ctx) {
		if (ctx.shift_expr_no_struct() == null)
			return visitAdd_expr_no_struct(ctx.add_expr_no_struct());

		if (ctx.getChild(1).getText().equals("<")) {
			Expression left = visitShift_expr_no_struct(ctx.shift_expr_no_struct());
			Expression right = visitAdd_expr_no_struct(ctx.add_expr_no_struct());

			return new RustLeftShiftExpression(currentCfg, locationOf(ctx, filePath), left, right);
		} else {
			Expression left = visitShift_expr_no_struct(ctx.shift_expr_no_struct());
			Expression right = visitAdd_expr_no_struct(ctx.add_expr_no_struct());

			return new RustRightShiftExpression(currentCfg, locationOf(ctx, filePath), left, right);
		}
	}

	@Override
	public Expression visitBit_and_expr_no_struct(Bit_and_expr_no_structContext ctx) {
		if (ctx.bit_and_expr_no_struct() == null)
			return visitShift_expr_no_struct(ctx.shift_expr_no_struct());

		Expression left = visitBit_and_expr_no_struct(ctx.bit_and_expr_no_struct());
		Expression right = visitShift_expr_no_struct(ctx.shift_expr_no_struct());

		return new RustAndBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_xor_expr_no_struct(Bit_xor_expr_no_structContext ctx) {
		if (ctx.bit_xor_expr_no_struct() == null)
			return visitBit_and_expr_no_struct(ctx.bit_and_expr_no_struct());

		Expression left = visitBit_xor_expr_no_struct(ctx.bit_xor_expr_no_struct());
		Expression right = visitBit_and_expr_no_struct(ctx.bit_and_expr_no_struct());

		return new RustXorBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitBit_or_expr_no_struct(Bit_or_expr_no_structContext ctx) {
		if (ctx.bit_or_expr_no_struct() == null)
			return visitBit_xor_expr_no_struct(ctx.bit_xor_expr_no_struct());

		Expression left = visitBit_or_expr_no_struct(ctx.bit_or_expr_no_struct());
		Expression right = visitBit_xor_expr_no_struct(ctx.bit_xor_expr_no_struct());

		return new RustOrBitwiseExpression(currentCfg, locationOf(ctx, filePath), left, right);
	}

	@Override
	public Expression visitCmp_expr_no_struct(Cmp_expr_no_structContext ctx) {
		Expression left = visitBit_or_expr_no_struct(ctx.bit_or_expr_no_struct(0));

		if (ctx.getChildCount() > 1) {
			Expression right = visitBit_or_expr_no_struct(ctx.bit_or_expr_no_struct(1));

			switch (ctx.getChild(1).getText()) {
			case "==":
				return new RustEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "!=":
				return new RustNotEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "<":
				return new RustLessExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case "<=":
				return new RustLessEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);
			case ">":
				// Since the greater equal sign is split in the g4 grammar, a
				// check is necessary
				if (ctx.getChild(ctx.getChildCount() - 2).getText().equals("="))
					return new RustGreaterEqualExpression(currentCfg, locationOf(ctx, filePath), left, right);

				return new RustGreaterExpression(currentCfg, locationOf(ctx, filePath), left, right);
			}
		}

		return left;
	}

	@Override
	public Expression visitAnd_expr_no_struct(And_expr_no_structContext ctx) {
		if (ctx.and_expr_no_struct() != null) {
			Expression and = visitAnd_expr_no_struct(ctx.and_expr_no_struct());
			Expression cmp = visitCmp_expr_no_struct(ctx.cmp_expr_no_struct());

			return new RustAndExpression(currentCfg, locationOf(ctx, filePath), and, cmp);
		}

		return visitCmp_expr_no_struct(ctx.cmp_expr_no_struct());
	}

	@Override
	public Expression visitOr_expr_no_struct(Or_expr_no_structContext ctx) {
		if (ctx.or_expr_no_struct() != null) {
			Expression or = visitOr_expr_no_struct(ctx.or_expr_no_struct());
			Expression and = visitAnd_expr_no_struct(ctx.and_expr_no_struct());

			return new RustOrExpression(currentCfg, locationOf(ctx, filePath), or, and);
		}

		return visitAnd_expr_no_struct(ctx.and_expr_no_struct());
	}

	@Override
	public Expression visitRange_expr_no_struct(Range_expr_no_structContext ctx) {
		CodeLocation location = locationOf(ctx, filePath);
		// no range (e.g., x)
		if (ctx.getChildCount() == 1 && ctx.or_expr_no_struct().size() == 1)
			return visitOr_expr_no_struct(ctx.or_expr_no_struct(0));

		// TODO the ranges with no start (e.g., ..x, ..=x and ..) are not
		// iterators, they are only used as slicing indexes (e.g., &arr[..x])
		boolean hasStart = ctx.getChild(0) instanceof Or_expr_no_structContext;
		boolean inclusive = ctx.getChild(hasStart ? 1 : 0).getText().equals("..=");
		int bounds = ctx.or_expr_no_struct().size();
		if (hasStart && bounds == 2) // x..y or x..=y
			return new RustRangeExpression(currentCfg, location, visitOr_expr_no_struct(ctx.or_expr_no_struct(0)),
					visitOr_expr_no_struct(ctx.or_expr_no_struct(1)), inclusive);
		else if (hasStart) // x..
			return new RustRangeFromExpression(currentCfg, location, visitOr_expr_no_struct(ctx.or_expr_no_struct(0)));
		else if (bounds == 1) // ..y or ..=y
			return new RustRangeToExpression(currentCfg, location, visitOr_expr_no_struct(ctx.or_expr_no_struct(0)),
					inclusive);
		else // ..
			return new RustRangeFullExpression(currentCfg, location);
	}

	@Override
	public Expression visitAssign_expr_no_struct(Assign_expr_no_structContext ctx) {
		Expression rangeExpr = visitRange_expr_no_struct(ctx.range_expr_no_struct());

		if (ctx.assign_expr_no_struct() != null) {
			Expression right = visitAssign_expr_no_struct(ctx.assign_expr_no_struct());

			switch (ctx.getChild(1).getText()) {
			case "=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						right);
			case "*=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustMulExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "/=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustDivExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "%=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustModExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "+=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustAddExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "-=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustSubExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "<<=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustLeftShiftExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case ">":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustRightShiftExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "&=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustAndBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "^=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustXorBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			case "|=":
				return new RustAssignment(currentCfg, locationOf(ctx, filePath), rangeExpr, rangeExpr.getStaticType(),
						new RustOrBitwiseExpression(currentCfg, locationOf(ctx, filePath), rangeExpr, right));
			}
		}

		return rangeExpr;
	}

	@Override
	public Expression visitIdent(IdentContext ctx) {
		// TODO: everything is mapped as a variable reference, included auto,
		// default, union
		return new RustVariableRef(currentCfg, locationOf(ctx, filePath), ctx.getText(), false);
	}

	@Override
	public Object visitAny_ident(Any_identContext ctx) {
		// TODO Auto-generated method stub
		return null;
	}

}
