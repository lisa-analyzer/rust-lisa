fn inc(r : &mut i32) {
	*r += 1;
}

fn main() {
	let mut x = 1;
	inc(&mut x);
	let y = x; // 2
}
