package com.zkmagic;

import java.io.*;
import java.util.zip.GZIPInputStream;

/** ZKM1, written by rune-study/export-mod.cjs. Coordinates are in 1/512 model units. */
record SpellMesh(Frame[] frames) {
    record Frame(short[] vertices, char[] indices, int[] colors) {}
    static SpellMesh read(InputStream source) throws IOException {
        try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(source)))){
            if(in.readInt()!=0x5a4b4d31||in.readInt()!=32)throw new IOException("Invalid ZKM1 header");
            Frame[] frames=new Frame[32];
            for(int f=0;f<frames.length;f++){
                int n=in.readUnsignedShort(),q=in.readUnsignedShort();
                if(n<3||q==0||q>12000||n>24000)throw new IOException("Invalid frame sizes");
                short[] xyz=new short[n*3];
                for(int i=0;i<xyz.length;i++)xyz[i]=in.readShort();
                char[] indices=new char[q*4];
                int[] rgb=new int[q];
                for(int i=0;i<q;i++){
                    rgb[i]=(in.readUnsignedByte()<<16)|(in.readUnsignedByte()<<8)|in.readUnsignedByte();
                    for(int j=0;j<4;j++){
                        char index=in.readChar();
                        if(index>=n)throw new IOException("Bad mesh vertex");
                        indices[i*4+j]=index;
                    }
                }
                frames[f]=new Frame(xyz,indices,rgb);
            }
            if(in.read()!=-1)throw new IOException("Trailing mesh data");
            return new SpellMesh(frames);
        }
    }
}
