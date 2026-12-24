AndroidIDE bundles PRoot for running Linux userland tools such as Gradle and
language servers on Android.

Binary source:
  Termux proot package (proot 5.1.107.105)
  https://github.com/termux/proot
  Copyright (C) 2015 STMicroelectronics, GPL v2 or later.

The bundled libproot.so has its libtalloc dependency renamed to libtalloc.so
so it can be packaged together with libtalloc.so and libandroid-shmem.so as
Android native libraries.

A Linux root filesystem is not bundled. Place one at:
  <app filesDir>/proot/rootfs
or package a rootfs archive at:
  assets/proot/rootfs.tar.gz or assets/proot/rootfs.tar.xz
