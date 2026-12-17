fn main() {
	let mut x = 1;
	let p = &mut x as *mut i32;
	unsafe {
		*p = 7;
	}
	let y = x; // 7
}
