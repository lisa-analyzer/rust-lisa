struct P {
	x : i32,
	q : Q
}

struct Q {
	y : i32
}

impl Q {
	fn gety(&self) -> i32 {
		self.y
	}

	fn incy(&mut self) {
		self.y += 10;
	}
}

impl P {
	fn bump(&mut self) {
		self.x += 1;
	}

	// methods called on self
	fn bump2(&mut self) {
		self.bump();
		self.bump();
	}

	fn bump4(&mut self) {
		self.bump2();
		self.bump2();
	}

	fn get(&self) -> i32 {
		self.x
	}

	fn twice(&self) -> i32 {
		self.get() * 2
	}

	// methods called on a field of self
	fn inner(&mut self) -> i32 {
		self.q.incy();
		self.q.gety()
	}
}

trait Shape {
	fn sides(&self) -> i32;

	fn double_sides(&self) -> i32 {
		2 * self.sides()
	}
}

impl Shape for Q {
	fn sides(&self) -> i32 {
		4
	}
}

// methods called on parameters
fn via_param(p : &mut P) {
	p.bump();
}

fn read_param(p : &P) -> i32 {
	p.get()
}

fn by_ref_ref(p : &&P) -> i32 {
	p.get()
}

fn by_value(p : P) -> i32 {
	p.get()
}

fn main() {
	let mut p = P { x : 1, q : Q { y : 2 } };
	via_param(&mut p);
	let a = p.x; // 2
	p.bump4();
	let b = p.x; // 6
	let c = read_param(&p); // 6
	// methods called on local references
	let r = &mut p;
	r.bump();
	let d = p.x; // 7
	let s = &p;
	let e = s.twice(); // 14
	let ss = &s;
	let f = ss.get(); // 7
	let g = by_ref_ref(&s); // 7
	// a method called on a field
	p.q.incy();
	let h = p.q.y; // 12
	let i = p.inner(); // 22
	let j = p.q.y; // 22
	// a variable named as the field q, whose method is called
	let q = Q { y : 0 };
	let k = q.double_sides(); // 8
	let l = by_value(p); // 7
}
