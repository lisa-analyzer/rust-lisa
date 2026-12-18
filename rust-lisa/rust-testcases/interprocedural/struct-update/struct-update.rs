struct P {
	x : i32,
	y : i32,
	z : i32
}

fn make(v : i32) -> P {
	P { x : v, y : v + 1, z : v + 2 }
}

fn main() {
	let p = P { x : 1, y : 2, z : 3 };
	let q = P { x : 10, ..p };
	let a = q.x; // 10
	let b = q.y; // 2
	let c = q.z; // 3
	let r = P { ..p };
	let d = r.x; // 1
	let s = P { z : 30, y : 20, ..make(5) };
	let e = s.x; // 5
	let f = s.y; // 20
	let g = s.z; // 30
	let mut t = P { y : 7, ..q };
	t.x = 0;
	let h = q.x; // 10
	let i = t.y; // 7
}
