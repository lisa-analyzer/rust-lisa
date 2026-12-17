struct Point {
	x : i32,
	y : i32
}

fn main() {
	// fields of tuples and structs, elements of arrays
	let mut t = (1, 2);
	let r = &mut t.0;
	*r = 10;
	let a = t.0; // 10

	let mut p = Point { x: 1, y: 2 };
	let q = &mut p.y;
	*q = 20;
	let b = p.y; // 20

	let mut v = [1, 2, 3];
	let w = &mut v[1];
	*w = 30;
	let c = v[1]; // 30

	// a reference copied into another variable
	let s = &mut t.1;
	let u = s;
	*u = 40;
	let d = t.1; // 40

	// a field holding a tuple
	let mut n = (1, (2, 3));
	let m = &mut n.1;
	(*m).0 = 50;
	let e = n.1 .0; // 50

	// ref in patterns
	let (ref mut k, _) = t;
	*k = 60;
	let f = t.0; // 60

	// values are copied, not aliased
	let mut z = t;
	z.0 = 70;
	let g = t.0; // 60
}
