package ae.alsafi.home;
class Rules {
static int wall(int day,int first,int style,boolean rotate){return rotate?Math.floorMod(style+day-first,7):style;}
static int rate(int size,int remaining){return size==0?0:Math.round(100f*(size-remaining)/size);}
static boolean training(String value){String s=value.toLowerCase(java.util.Locale.ROOT);return s.matches(".*(safi|الصافي|صافي|tccc|cbrne|ecg|muse|openai|chatgpt|chatgpt|bard|gemini|copilot|claude|anthropic|grok|deepseek|perplexity|mistral|le chat|notebooklm|notebook lm|heygen|elevenlabs|higgsfield|midjourney|canva|capcut|meta ai|qwen|chatbot|chatsonic|gamma.app|runwayml|suno|manus|poe.app|character.ai|ذكاء اصطناعي).*")||s.matches(".*\\bai\\b.*");}
static int gesture(float start,float dx,float dy,float w,float min,boolean top,boolean bottom,long elapsed){if(elapsed>650)return -1;if(Math.abs(dy)>Math.max(min,Math.abs(dx)*1.5f))return dy>0?(top?0:-1):(bottom?1:-1);if(Math.abs(dx)<=Math.max(min,Math.abs(dy)*1.5f))return -1;if(dx>0)return start<w*.30f?2:3;return start>w*.70f?3:4;}
static int next(int page,int delta,int count){return (page+delta+count)%count;}
static String[] keys={
"whatsapp|facebook|instagram|telegram|snapchat|messenger|tiktok|twitter|discord|viber|gmail|outlook|contacts|dialer|messaging|messages|signal private|zoom|teams|واتساب|اتصال|رسائل|الهاتف| التواصل",
"udemy|coursera|academy|training|education|classroom|kindle|books|reader|duolingo|moodle|deployed|تعليم|مدرس|كتب|تدريب|أكاديم",
"linkedin|bayut|dubizzle|property|properties|real estate|business|realtor|excel|powerpoint|office|عقار|أعمال",
"ecg|tccc|cbrn|medic|first aid|medscape|health|seha|daman|aha |طبي|صحة|إسعاف",
"muse|chatgpt|openai|gemini|claude|canva|capcut|heygen|elevenlabs|copilot|perplexity|adobe",
"bank|adcb|adib|enbd|paypal|wallet|finance|money|مصرف|بنك|محفظة",
"tamm|uaepass|uae pass|ae.gov.|gov.ae|sanad|moi |شرطة|حكوم|سند",
"amazon|noon|talabat|deliveroo|carrefour|shopping|temu|shein|طلبات|تسوق",
"maps|uber|careem|flight|booking|airbnb|etihad air|waze|taxi|طيران|خرائط",
"gallery|photos|camera|myfiles|files|google drive|apps.docs|onedrive|dropbox|document|ملفات|صور|الكاميرا|الاستوديو",
"youtube|netflix|spotify|music|video|game|ألعاب|موسيقى"
};
static int group(String s,int category){
s=s.toLowerCase(java.util.Locale.ROOT);
if(s.contains("whatsapp")||s.contains("واتساب"))return 0;
if(s.contains("ecg")||s.contains("tccc")||s.contains("cbrn"))return 3;
for(int i=0;i<keys.length;i++) for(String k:keys[i].split("[|]"))if(s.contains(k))return i;
return category==4?0:category==6?8:category==3?9:category>=0&&category<=2?10:11;
}
}
