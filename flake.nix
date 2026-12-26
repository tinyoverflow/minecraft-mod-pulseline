{
  description = "Development environment for Pulseline";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-26.11";

  outputs = { nixpkgs, ... }:
    let
      system = "x86_64-linux";
      pkgs = nixpkgs.legacyPackages.${system};
      # Native libraries that Minecraft loads at runtime
      libs = with pkgs; [
        libGL
        vulkan-loader
        wayland
        libxkbcommon
        libx11
        libxcursor
        libxext
        libxi
        libxinerama
        libxrandr
        libxxf86vm
        libxcb
        openal
        libpulseaudio
        udev
        stdenv.cc.cc.lib
      ];
    in
    {
      devShells.${system}.default = pkgs.mkShell {
        # xvfb-run: client tests without a visible window
        packages = [ pkgs.jdk25 pkgs.xvfb-run ];
        JAVA_HOME = pkgs.jdk25.home;
        LD_LIBRARY_PATH = pkgs.lib.makeLibraryPath libs;
        # Software driver for machines without a graphics card, only used on request
        PULSELINE_MESA = "${pkgs.mesa}";
      };
    };
}
