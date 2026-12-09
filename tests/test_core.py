import pytest
from app.core import parse_youtube_url, display_size, estimate_audio_size

@pytest.mark.parametrize('url,want',[
    ('https://youtu.be/Ddm7VUgw5Vw?si=test','https://www.youtube.com/watch?v=Ddm7VUgw5Vw'),
    ('https://www.youtube.com/shorts/Ddm7VUgw5Vw','https://www.youtube.com/watch?v=Ddm7VUgw5Vw'),
    ('https://www.youtube.com/watch?v=Ddm7VUgw5Vw','https://www.youtube.com/watch?v=Ddm7VUgw5Vw'),
    ('https://www.youtube.com/playlist?list=PLabc12345','https://www.youtube.com/playlist?list=PLabc12345'),
])
def test_urls(url,want): assert parse_youtube_url(url)==want

@pytest.mark.parametrize('url',[
    'file:///etc/passwd','http://127.0.0.1:9999/private',
    'https://youtube.com.evil.test/watch?v=Ddm7VUgw5Vw',
    'https://evil.example/watch?v=Ddm7VUgw5Vw',
    'https://user:pw@youtube.com/watch?v=Ddm7VUgw5Vw',
])
def test_reject(url):
    with pytest.raises(ValueError): parse_youtube_url(url)

def test_size():
    assert display_size(1048576)=='1.0 MB'
    assert display_size(None)=='Unknown'
    assert estimate_audio_size(60,320)==2400000
