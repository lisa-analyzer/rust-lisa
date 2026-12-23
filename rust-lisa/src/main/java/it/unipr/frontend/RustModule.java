package it.unipr.frontend;

import it.unipr.cfg.type.composite.enums.RustEnumType;
import it.unipr.libraries.LibrarySpecificationProvider;
import it.unipr.rust.antlr.RustParser.Mod_bodyContext;
import it.unive.lisa.program.CodeUnit;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.ProgramUnit;
import it.unive.lisa.program.cfg.CodeLocation;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.tuple.Pair;

/**
 * A Rust module: the crate root, or a module declared by {@code mod}, either
 * inline ({@code mod m { .. }}) or in its own file ({@code mod m;}). Each
 * module but the crate root is a {@link CodeUnit} named after its path from the
 * crate root (e.g., {@code geometry::shapes}), holding its functions. The
 * structs, enums and traits declared in a module are named after its path too
 * (e.g., {@code geometry::Point}), while the items of the crate root keep their
 * names. A module records the items declared in it and the names imported by
 * its {@code use} declarations, to resolve the names used in its code.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustModule {

	/**
	 * The bound on the imports followed when resolving a name, so that cyclic
	 * imports (e.g., {@code use a::b;} in a module and {@code use b::a;} in
	 * another) do not loop.
	 */
	private static final int MAX_IMPORTS = 32;

	private final String path;

	private final RustModule parent;

	private final ProgramUnit unit;

	private final String filePath;

	private final String directory;

	private final Mod_bodyContext body;

	private final Map<String, RustModule> modules = new HashMap<>();

	private final Set<String> functions = new HashSet<>();

	/**
	 * The names of the associated functions of the crate (see
	 * {@link #declareAssociatedFunction(String)}), recorded in the crate root.
	 */
	private final Set<String> associated = new HashSet<>();

	private final Set<String> types = new HashSet<>();

	private final Map<String, Global> globals = new HashMap<>();

	private final Map<String, List<String>> imports = new HashMap<>();

	private final List<List<String>> globs = new ArrayList<>();

	/**
	 * The names being looked up in this module through its imports, that are
	 * not looked up again while they are (see {@link #lookup(String, int)}).
	 */
	private final Set<String> lookingUp = new HashSet<>();

	/**
	 * The names of the functions or of the variants being resolved in this
	 * module, that are not resolved again while they are (see
	 * {@link #resolveFunction(String)} and {@link #resolveVariant(String)}).
	 */
	private final Set<String> resolving = new HashSet<>();

	/**
	 * Builds the crate root.
	 *
	 * @param unit      the unit of the crate root, holding its functions
	 * @param filePath  the file of the crate root
	 * @param directory the directory where the files of its modules are
	 * @param body      the items of the crate root
	 */
	public RustModule(ProgramUnit unit, String filePath, String directory, Mod_bodyContext body) {
		this(null, "", unit, filePath, directory, body);
	}

	private RustModule(RustModule parent, String path, ProgramUnit unit, String filePath, String directory,
			Mod_bodyContext body) {
		this.parent = parent;
		this.path = path;
		this.unit = unit;
		this.filePath = filePath;
		this.directory = directory;
		this.body = body;
	}

	/**
	 * Declares a module in this one, adding its unit to the program.
	 *
	 * @param name     the name of the module
	 * @param location the location where the module is declared
	 * @param filePath the file holding the items of the module
	 * @param body     the items of the module
	 *
	 * @return the module
	 */
	public RustModule declareModule(String name, CodeLocation location, String filePath, Mod_bodyContext body) {
		String path = qualify(name);
		CodeUnit unit = new CodeUnit(location, getProgram(), path);
		getProgram().addUnit(unit);
		RustModule module = new RustModule(this, path, unit, filePath, new File(directory, name).getPath(), body);
		modules.put(name, module);
		return module;
	}

	/**
	 * Declares a function in this module.
	 *
	 * @param name the name of the function
	 */
	public void declareFunction(String name) {
		functions.add(name);
	}

	/**
	 * Declares an associated function with no {@code self} parameter of an impl
	 * block or of a trait (with its default body) declared in this module
	 * (e.g., {@code new} of {@code impl S { fn new() -> S { ... } }}), that is,
	 * a function of a type or a trait that a call to a function of the crate
	 * root by its name, if not qualified, would be resolved to as well (see
	 * {@link #resolveFunction(String)}).
	 *
	 * @param name the name of the function
	 */
	public void declareAssociatedFunction(String name) {
		getRoot().associated.add(name);
	}

	/**
	 * Declares a constant or a static in this module, as a global of its unit.
	 *
	 * @param global the global
	 */
	public void declareGlobal(Global global) {
		globals.put(global.getName(), global);
	}

	/**
	 * Declares a struct, an enum or a trait in this module.
	 *
	 * @param name the name of the type
	 *
	 * @return the full name of the type
	 */
	public String declareType(String name) {
		types.add(name);
		return qualify(name);
	}

	/**
	 * Records an import of this module, e.g., {@code use geometry::Point;} or
	 * {@code use geometry::double as twice;}.
	 *
	 * @param alias  the name the imported item has in this module
	 * @param target the path of the imported item
	 */
	public void addImport(String alias, List<String> target) {
		imports.put(alias, target);
	}

	/**
	 * Records a glob import of this module, e.g., {@code use geometry::*;}.
	 *
	 * @param target the path of the module whose items are imported
	 */
	public void addGlob(List<String> target) {
		globs.add(target);
	}

	/**
	 * Yields the full name of an item declared in this module.
	 *
	 * @param name the name of the item
	 *
	 * @return the full name of the item
	 */
	public String qualify(String name) {
		return path.isEmpty() ? name : path + "::" + name;
	}

	/**
	 * Yields the name of the unit (a module, a struct, an enum or a trait)
	 * denoted by the given path in this module, e.g., {@code geometry::shapes}
	 * or {@code super::Point}.
	 *
	 * @param segments the segments of the path
	 *
	 * @return the name of the unit, or {@code null} if the path denotes no unit
	 *             of the crate
	 */
	public String resolveUnit(List<String> segments) {
		Object target = walk(segments, 0);
		return target instanceof RustModule ? ((RustModule) target).unit.getName() : (String) target;
	}

	/**
	 * Yields the full name of the struct, enum or trait denoted by the given
	 * path in this module, e.g., {@code Point} or {@code geometry::Point}.
	 *
	 * @param segments the segments of the path
	 *
	 * @return the full name of the type, or {@code null} if the path denotes no
	 *             type of the crate
	 */
	public String resolveType(List<String> segments) {
		Object target = walk(segments, 0);
		return target instanceof String ? (String) target : null;
	}

	/**
	 * Yields the qualifier and the name of the function called by its name in
	 * this module, that is, a function declared in this module or imported by a
	 * {@code use} declaration, also through the ones of the module it is
	 * imported from (e.g., {@code f} after {@code use m::f;}, where {@code m}
	 * declares {@code pub use self::n::f;}). Calls to the functions of the
	 * crate root are not qualified (as they were before modules were
	 * supported), unless a module declares a function with the same name, or a
	 * type or a trait an associated function with the same name (e.g.,
	 * {@code new}, with {@code fn new() -> i32} in the crate root and
	 * {@code fn new() -> S} in {@code impl S}, see
	 * {@link #declareAssociatedFunction(String)}), that the call would be
	 * resolved to as well. A name met again while it is being resolved in this
	 * module (e.g., through the glob import {@code use super::*;} of a module
	 * whose parent imports the module by {@code use m::*;}) denotes nothing
	 * more.
	 *
	 * @param name the name used in the call
	 *
	 * @return the qualifier and the name of the function, or {@code null} if
	 *             the function is not declared in the crate (e.g., {@code drop}
	 *             of the prelude, an extern function, or a function imported by
	 *             a glob import from outside the crate), unless it is imported
	 *             from outside the crate by its name, or by a glob import from
	 *             a module modeled by a library (see
	 *             {@link LibrarySpecificationProvider}): the qualifier is then
	 *             the path of its module (e.g., {@code std::mem} for
	 *             {@code use std::mem::swap;}, or {@code std::cmp} for
	 *             {@code max} after {@code use std::cmp::*;}, see
	 *             {@link #externalPath(List)})
	 */
	public Pair<String, String> resolveFunction(String name) {
		if (functions.contains(name))
			return Pair.of(qualifierOf(name), name);

		if (!resolving.add(name))
			return null;
		try {
			List<String> imported = imports.get(name);
			if (imported != null && imported.size() > 1) {
				Object container = walk(imported.subList(0, imported.size() - 1), 0);
				String target = imported.get(imported.size() - 1);
				if (container instanceof RustModule)
					return ((RustModule) container).resolveFunction(target);
				if (container == null)
					// a function outside the crate, that is not resolved by its
					// name in the units of the crate
					return Pair.of(externalPath(imported.subList(0, imported.size() - 1)), target);
			}

			for (List<String> glob : globs) {
				Object container = walk(glob, 0);
				if (container instanceof RustModule) {
					Pair<String, String> function = ((RustModule) container).resolveFunction(name);
					if (function != null)
						return function;
				} else if (container == null
						&& LibrarySpecificationProvider.isFunctionAvailable(externalPath(glob), name))
					// a function outside the crate modeled by a library (e.g.,
					// max after use std::cmp::*;)
					return Pair.of(externalPath(glob), name);
			}

			return null;
		} finally {
			resolving.remove(name);
		}
	}

	/**
	 * Yields the enum and the variant denoted by the given name in this module,
	 * that is, a variant of an enum of the crate imported by a {@code use}
	 * declaration (e.g., {@code Red} after {@code use Color::*;} or
	 * {@code use Color::Red;}, or {@code R} after
	 * {@code use Color::Red as R;}), also through the ones of the module it is
	 * imported from (e.g., {@code Red} after {@code use m::*;}, where {@code m}
	 * declares {@code pub use Color::*;}). As in Rust, the name denotes the
	 * variant also as a pattern (e.g., {@code Red => 1}), where it is not a
	 * variable.
	 *
	 * @param name the name
	 *
	 * @return the full name of the enum and the name of the variant, or
	 *             {@code null} if the name denotes no variant
	 */
	public Pair<String, String> resolveVariant(String name) {
		if (!resolving.add(name))
			return null;
		try {
			List<String> imported = imports.get(name);
			if (imported != null && imported.size() > 1) {
				List<String> path = imported.subList(0, imported.size() - 1);
				String target = imported.get(imported.size() - 1);
				Object container = walk(path, 0);
				if (container instanceof RustModule)
					return ((RustModule) container).resolveVariant(target);
				return variantOf(container, target);
			}

			for (List<String> glob : globs) {
				Object container = walk(glob, 0);
				Pair<String, String> variant = container instanceof RustModule
						? ((RustModule) container).resolveVariant(name)
						: variantOf(container, name);
				if (variant != null)
					return variant;
			}

			return null;
		} finally {
			resolving.remove(name);
		}
	}

	/**
	 * Yields the given enum and variant, if {@code container} is the full name
	 * of an enum of the crate with such variant, or {@code null} otherwise.
	 */
	private static Pair<String, String> variantOf(Object container, String variant) {
		if (container instanceof String && RustEnumType.has((String) container)
				&& RustEnumType.get((String) container).getUnit().getVariant(variant) != null)
			return Pair.of((String) container, variant);
		return null;
	}

	/**
	 * Yields the constant or the static denoted by the given path in this
	 * module, e.g., {@code MAX}, {@code geometry::ORIGIN} or
	 * {@code super::MAX}: one declared in the module of the path, or, for a
	 * name, in this module or imported by a {@code use} declaration.
	 *
	 * @param segments the segments of the path
	 *
	 * @return the global of the constant or the static, or {@code null} if the
	 *             path denotes none
	 */
	public Global resolveGlobal(List<String> segments) {
		String name = segments.get(segments.size() - 1);
		if (segments.size() > 1) {
			Object container = walk(segments.subList(0, segments.size() - 1), 0);
			return container instanceof RustModule ? ((RustModule) container).globals.get(name) : null;
		}

		if (globals.containsKey(name))
			return globals.get(name);

		List<String> imported = imports.get(name);
		if (imported != null && imported.size() > 1)
			return resolveGlobal(imported);

		for (List<String> glob : globs) {
			Object container = walk(glob, 0);
			if (container instanceof RustModule && ((RustModule) container).globals.containsKey(name))
				return ((RustModule) container).globals.get(name);
		}

		return null;
	}

	private String qualifierOf(String function) {
		return parent != null || getRoot().declaredInModules(function) || getRoot().associated.contains(function)
				? unit.getName()
				: null;
	}

	private boolean declaredInModules(String function) {
		for (RustModule module : modules.values())
			if (module.functions.contains(function) || module.declaredInModules(function))
				return true;
		return false;
	}

	/**
	 * Yields the module or the full name of the type denoted by the given name
	 * in this module: a module or a type declared in it, or imported by a
	 * {@code use} declaration. A name met again while it is being looked up
	 * through the imports of this module denotes nothing (e.g., {@code std},
	 * looked up through the glob import {@code use std::mem::*;} that starts
	 * with it): looking it up again would follow the same imports, finding
	 * nothing more.
	 */
	private Object lookup(String name, int depth) {
		if (modules.containsKey(name))
			return modules.get(name);
		if (types.contains(name))
			return qualify(name);

		if (depth > MAX_IMPORTS || !lookingUp.add(name))
			return null;

		try {
			List<String> imported = imports.get(name);
			if (imported != null)
				return walk(imported, depth + 1);

			for (List<String> glob : globs) {
				Object container = walk(glob, depth + 1);
				if (container instanceof RustModule) {
					RustModule module = (RustModule) container;
					if (module.modules.containsKey(name))
						return module.modules.get(name);
					if (module.types.contains(name))
						return module.qualify(name);
				}
			}

			return null;
		} finally {
			lookingUp.remove(name);
		}
	}

	/**
	 * Yields the module or the full name of the type denoted by the given path
	 * in this module. A path starts from the crate root ({@code crate}), this
	 * module ({@code self}), its parent ({@code super}), or a name in this
	 * module, else in the crate root (as paths in Rust 2015). A name imported
	 * by a {@code use} declaration denotes the imported item, even when it is
	 * outside the crate (e.g., {@code HashMap} after
	 * {@code use std::collections::HashMap;}): it is not looked up in the crate
	 * root.
	 */
	private Object walk(List<String> segments, int depth) {
		if (segments.isEmpty())
			return null;

		Object current = this;
		int i = 0;
		switch (segments.get(0)) {
		case "crate":
			current = getRoot();
			i = 1;
			break;
		case "self":
			i = 1;
			break;
		case "super":
			break;
		default:
			current = lookup(segments.get(0), depth);
			if (current == null && !imports.containsKey(segments.get(0)))
				current = getRoot().lookup(segments.get(0), depth);
			i = 1;
		}

		for (; i < segments.size() && current != null; i++) {
			if (!(current instanceof RustModule))
				// e.g., an item of a type
				return null;
			RustModule module = (RustModule) current;
			String segment = segments.get(i);
			current = segment.equals("super") ? module.parent
					: segment.equals("self") ? module : module.lookup(segment, depth);
		}

		return current;
	}

	/**
	 * Yields the path of an item outside the crate (e.g., of the standard
	 * library) denoted by the given path in this module: the path as written,
	 * where a first name imported by a {@code use} declaration is replaced by
	 * the imported path (e.g., {@code std::mem} for {@code mem}, after
	 * {@code use std::mem;}), and the leading {@code ::} of the crate root is
	 * dropped (e.g., {@code std::cmp} for {@code ::std::cmp}, as in Rust 2015).
	 *
	 * @param segments the segments of the path
	 *
	 * @return the path of the item
	 */
	public String externalPath(List<String> segments) {
		List<String> path = new ArrayList<>(segments);
		if (path.size() > 1 && path.get(0).equals("crate"))
			path.remove(0);
		else if (imports.containsKey(path.get(0)))
			path.addAll(0, imports.get(path.remove(0)));
		else if (getRoot().imports.containsKey(path.get(0)))
			path.addAll(0, getRoot().imports.get(path.remove(0)));
		return String.join("::", path);
	}

	/**
	 * Yields the crate root.
	 *
	 * @return the crate root
	 */
	public RustModule getRoot() {
		return parent == null ? this : parent.getRoot();
	}

	/**
	 * Yields whether this module is the crate root.
	 *
	 * @return whether this module is the crate root
	 */
	public boolean isRoot() {
		return parent == null;
	}

	/**
	 * Yields the module with the given name declared in this one.
	 *
	 * @param name the name of the module
	 *
	 * @return the module, or {@code null} if no such module is declared
	 */
	public RustModule getModule(String name) {
		return modules.get(name);
	}

	/**
	 * Yields the unit of this module, holding its functions.
	 *
	 * @return the unit of this module
	 */
	public ProgramUnit getUnit() {
		return unit;
	}

	/**
	 * Yields the program this module belongs to.
	 *
	 * @return the program
	 */
	public Program getProgram() {
		return unit.getProgram();
	}

	/**
	 * Yields the file holding the items of this module.
	 *
	 * @return the file path
	 */
	public String getFilePath() {
		return filePath;
	}

	/**
	 * Yields the directory where the files of the modules declared by
	 * {@code mod m;} in this one are: {@code m.rs} or {@code m/mod.rs} in it.
	 *
	 * @return the directory
	 */
	public String getDirectory() {
		return directory;
	}

	/**
	 * Yields the items of this module.
	 *
	 * @return the items of this module
	 */
	public Mod_bodyContext getBody() {
		return body;
	}

	@Override
	public String toString() {
		return path.isEmpty() ? "crate" : path;
	}
}
