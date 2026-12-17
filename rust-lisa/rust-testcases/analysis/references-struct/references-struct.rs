struct Point {
	x : i32,
	y : i32
}

fn main() {
	let mut a = Point { x: 1, y: 2 };
	let r = &mut a;
	r.x = 10;
	let rr = &r;
	let b = a.x;  // 10
	let c = rr.y; // 2
}
