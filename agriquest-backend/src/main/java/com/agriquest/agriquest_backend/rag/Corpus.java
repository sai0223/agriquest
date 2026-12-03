package com.agriquest.agriquest_backend.rag;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.ai.document.Document;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

final class Corpus {
    record Source(String id,String title,String url,String topic,String file,String sha256) {}
    static List<Document> load(Path root, ObjectMapper json) throws Exception {
        root = root.toRealPath();
        var docs = new ArrayList<Document>();
        var ids = new HashSet<String>();
        for (var s : json.readValue(Files.readAllBytes(root.resolve("sources.json")), Source[].class)) {
            Path path = root.resolve(s.file()).toRealPath();
            if (!ids.add(s.id()) || !path.startsWith(root) || !s.id().matches("[a-z0-9-]+"))
                throw new IOException("Invalid knowledge manifest entry");
            byte[] bytes = Files.readAllBytes(path);
            if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(s.sha256()))
                throw new IOException("Unapproved revision: " + s.id());
            int before = docs.size();
            if (s.file().endsWith(".pdf")) {
                try (var pdf = Loader.loadPDF(bytes)) {
                    var stripper = new PDFTextStripper();
                    for (int page=1; page<=pdf.getNumberOfPages(); page++) {
                        stripper.setStartPage(page);
                        stripper.setEndPage(page);
                        chunk(docs,s,"PDF page " + page,stripper.getText(pdf));
                    }
                }
            } else if (s.file().endsWith(".md") || s.file().endsWith(".txt")) {
                String section = "Introduction";
                var block = new StringBuilder();
                for (String line : new String(bytes,StandardCharsets.UTF_8).split("\\R")) {
                    if (line.startsWith("#")) {
                        chunk(docs,s,section,block.toString());
                        section = line.replaceFirst("^#+\\s*", "");
                        block.setLength(0);
                    } else block.append(line).append(' ');
                }
                chunk(docs,s,section,block.toString());
            } else throw new IOException("Unsupported document type");
            if (before == docs.size()) throw new IOException("No extractable text: " + s.id());
        }
        return List.copyOf(docs);
    }

    private static void chunk(List<Document> docs, Source s, String location, String raw) {
        String text = raw.replaceAll("[\\p{Cntrl}\\s]+"," ").strip();
        int start=0;
        while (start < text.length()) {
            int end=Math.min(start+1100,text.length());
            if (end < text.length()) {
                int sentence=text.lastIndexOf(". ",end-1);
                int word=text.lastIndexOf(' ',end);
                if (sentence>start+400) end=sentence+1;
                else if (word>start) end=word;
            }
            String part=text.substring(start,end).strip();
            if (part.length()>=30) {
                var meta=Map.<String,Object>of("documentId",s.id(),"title",s.title(),"url",s.url(),
                    "location",location,"topic",s.topic(),"sha256",s.sha256());
                String id=UUID.nameUUIDFromBytes((s.toString()+":"+location+":"+start+":"+part).getBytes(StandardCharsets.UTF_8)).toString();
                docs.add(new Document(id,part,meta));
            }
            start=end;
        }
    }
}
