# Vercel — porta de entrada da aplicação

O Vercel não executa aplicações Java, então ele serve como **front door**: toda requisição
feita ao domínio do Vercel é repassada (rewrite) ao serviço no Render, onde o Spring Boot
roda. O navegador só enxerga o domínio do Vercel.

1. No Vercel: **Add New > Project**, importe o repositório e defina **Root Directory** como
   `lab04/vercel` (Framework Preset: *Other*).
2. O `vercel.json` já aponta para `https://moeda-estudantil-er6s.onrender.com`. Se o serviço no Render
   for recriado com outra URL, atualize o campo `destination` antes do deploy.
3. Faça o deploy. Cookies de sessão e redirecionamentos passam normalmente pelo proxy
   (a aplicação usa redirecionamentos relativos).
