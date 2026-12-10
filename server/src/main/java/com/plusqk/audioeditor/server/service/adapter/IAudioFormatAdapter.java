package com.plusqk.audioeditor.server.service.adapter;

import com.plusqk.audioeditor.server.exception.ProcessingException;
import java.io.File;

public interface IAudioFormatAdapter {
    File convert(File inputFile, String targetFormat) throws ProcessingException;
    boolean supports(String format);
}