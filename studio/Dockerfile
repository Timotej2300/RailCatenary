FROM python:3.12-slim
WORKDIR /app
COPY server.py .
COPY static static
ENV RC_HOST=0.0.0.0 RC_HTTPS=1 RC_DB=/data/studio.db
RUN useradd -r rc && mkdir /data && chown rc /data
USER rc
CMD ["python3","server.py"]
