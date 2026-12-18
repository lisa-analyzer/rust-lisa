struct P {
	x : i32,
	y : i32
}

impl P {
	fn add(&mut self, d : (i32, i32)) {
		self.x += d.0;
		self.y += d.1;
	}
}

fn second(t : (i32, i32)) -> i32 {
	t.1
}

fn swap(t : (i32, i32)) -> (i32, i32) {
	(t.1, t.0)
}

fn make(a : i32) -> (i32, i32) {
	(a, a + 1)
}

// the tuple is copied
fn reset(mut t : (i32, i32)) -> i32 {
	t.0 = 100;
	t.0
}

fn third(t : (f64, bool, u8)) -> u8 {
	t.2
}

fn sum(t : &(i32, i32)) -> i32 {
	t.0 + t.1
}

fn incr(t : &mut (i32, i32)) {
	t.0 += 1;
}

fn sum_array(a : [i32; 2]) -> i32 {
	a[0] + a[1]
}

fn first(s : &[i32]) -> i32 {
	s[0]
}

fn main() {
	let t = (1, 2);
	let a = second(t); // 2
	let b = second((3, 4)); // 4
	let typed : (i32, i32) = (5, 6);
	let c = second(typed); // 6
	let x = 7;
	let y = 8;
	let d = second((x, y)); // 8
	let e = second(make(9)); // 10
	let s = swap(t);
	let f = s.0; // 2
	let g = reset(t); // 100
	let h = t.0; // 1
	let i = third((1.5, true, 7)); // 7
	let j = sum(&t); // 3
	let mut u = (3, 4);
	incr(&mut u);
	let k = u.0; // 4
	let mut p = P { x : 1, y : 2 };
	p.add((10, 20));
	let l = p.x; // 11
	let m = p.y; // 22
	let n = sum_array([x, y]); // 15
	let arr = [x, y];
	let o = first(&arr); // 7
}
