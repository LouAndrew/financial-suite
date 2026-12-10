/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
//
//import org.apache.batik.transcoder.TranscoderInput;
//import org.apache.batik.transcoder.TranscoderOutput;
//import org.apache.batik.transcoder.image.PNGTranscoder;
//import java.io.FileInputStream;
//import java.io.FileOutputStream;
//import java.io.InputStream;
//import java.io.OutputStream;
//
//package shop_pos;
//
///**
// *
// * @author louis
// */
//public class imageConvertor {
//    
//    public static void convertSvgToPng(String svjPath,String pngPath,int width,int height) throws Exception{
//        //create the png transcoder
//        PNGTranscoder transcoder = new PNGTranscoder();
//        
//        //setting the desired output dimensions
//        if(width > 0){
//            transcoder.addTranscodingHint(PNGTranscoder.KEY_WIDTH,(float)width);
//        }
//        
//        if(height > 0){
//            transcoder.addTranscodingHint(PNGTranscoder.KEY_HEIGHT,(float)height);
//
//        }
//        
//        try(InputStream svjStream = new FileInputStream(svjPath);
//            OutputStream pngStream = new FileOutputStream(pngPath)){
//            
//            //setting up input and output streams
//            TranscoderInput input = new TranscoderInput(svjStream);
//            TranscoderOutput output = new TranscoderInput(pngStream);
//            
//            //performing the conversion
//            transcoder.transcode(input,output);
//        }
//    }
//    
//}