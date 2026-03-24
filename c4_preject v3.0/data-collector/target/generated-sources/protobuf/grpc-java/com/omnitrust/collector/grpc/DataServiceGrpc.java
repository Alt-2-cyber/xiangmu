package com.omnitrust.collector.grpc;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 * <pre>
 * 数据采集服务定义
 * </pre>
 */
@javax.annotation.Generated(
    value = "by gRPC proto compiler (version 1.62.2)",
    comments = "Source: data_service.proto")
@io.grpc.stub.annotations.GrpcGenerated
public final class DataServiceGrpc {

  private DataServiceGrpc() {}

  public static final java.lang.String SERVICE_NAME = "com.omnitrust.collector.DataService";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest,
      com.omnitrust.collector.grpc.CollectResponse> getCollectMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "Collect",
      requestType = com.omnitrust.collector.grpc.CollectRequest.class,
      responseType = com.omnitrust.collector.grpc.CollectResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest,
      com.omnitrust.collector.grpc.CollectResponse> getCollectMethod() {
    io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest, com.omnitrust.collector.grpc.CollectResponse> getCollectMethod;
    if ((getCollectMethod = DataServiceGrpc.getCollectMethod) == null) {
      synchronized (DataServiceGrpc.class) {
        if ((getCollectMethod = DataServiceGrpc.getCollectMethod) == null) {
          DataServiceGrpc.getCollectMethod = getCollectMethod =
              io.grpc.MethodDescriptor.<com.omnitrust.collector.grpc.CollectRequest, com.omnitrust.collector.grpc.CollectResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "Collect"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.omnitrust.collector.grpc.CollectRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.omnitrust.collector.grpc.CollectResponse.getDefaultInstance()))
              .setSchemaDescriptor(new DataServiceMethodDescriptorSupplier("Collect"))
              .build();
        }
      }
    }
    return getCollectMethod;
  }

  private static volatile io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest,
      com.omnitrust.collector.grpc.CollectResponse> getCollectStreamMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "CollectStream",
      requestType = com.omnitrust.collector.grpc.CollectRequest.class,
      responseType = com.omnitrust.collector.grpc.CollectResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.CLIENT_STREAMING)
  public static io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest,
      com.omnitrust.collector.grpc.CollectResponse> getCollectStreamMethod() {
    io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest, com.omnitrust.collector.grpc.CollectResponse> getCollectStreamMethod;
    if ((getCollectStreamMethod = DataServiceGrpc.getCollectStreamMethod) == null) {
      synchronized (DataServiceGrpc.class) {
        if ((getCollectStreamMethod = DataServiceGrpc.getCollectStreamMethod) == null) {
          DataServiceGrpc.getCollectStreamMethod = getCollectStreamMethod =
              io.grpc.MethodDescriptor.<com.omnitrust.collector.grpc.CollectRequest, com.omnitrust.collector.grpc.CollectResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.CLIENT_STREAMING)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "CollectStream"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.omnitrust.collector.grpc.CollectRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.omnitrust.collector.grpc.CollectResponse.getDefaultInstance()))
              .setSchemaDescriptor(new DataServiceMethodDescriptorSupplier("CollectStream"))
              .build();
        }
      }
    }
    return getCollectStreamMethod;
  }

  private static volatile io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest,
      com.omnitrust.collector.grpc.CollectResponse> getCollectBidirectionalStreamMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "CollectBidirectionalStream",
      requestType = com.omnitrust.collector.grpc.CollectRequest.class,
      responseType = com.omnitrust.collector.grpc.CollectResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.BIDI_STREAMING)
  public static io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest,
      com.omnitrust.collector.grpc.CollectResponse> getCollectBidirectionalStreamMethod() {
    io.grpc.MethodDescriptor<com.omnitrust.collector.grpc.CollectRequest, com.omnitrust.collector.grpc.CollectResponse> getCollectBidirectionalStreamMethod;
    if ((getCollectBidirectionalStreamMethod = DataServiceGrpc.getCollectBidirectionalStreamMethod) == null) {
      synchronized (DataServiceGrpc.class) {
        if ((getCollectBidirectionalStreamMethod = DataServiceGrpc.getCollectBidirectionalStreamMethod) == null) {
          DataServiceGrpc.getCollectBidirectionalStreamMethod = getCollectBidirectionalStreamMethod =
              io.grpc.MethodDescriptor.<com.omnitrust.collector.grpc.CollectRequest, com.omnitrust.collector.grpc.CollectResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.BIDI_STREAMING)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "CollectBidirectionalStream"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.omnitrust.collector.grpc.CollectRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.omnitrust.collector.grpc.CollectResponse.getDefaultInstance()))
              .setSchemaDescriptor(new DataServiceMethodDescriptorSupplier("CollectBidirectionalStream"))
              .build();
        }
      }
    }
    return getCollectBidirectionalStreamMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static DataServiceStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<DataServiceStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<DataServiceStub>() {
        @java.lang.Override
        public DataServiceStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new DataServiceStub(channel, callOptions);
        }
      };
    return DataServiceStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static DataServiceBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<DataServiceBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<DataServiceBlockingStub>() {
        @java.lang.Override
        public DataServiceBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new DataServiceBlockingStub(channel, callOptions);
        }
      };
    return DataServiceBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static DataServiceFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<DataServiceFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<DataServiceFutureStub>() {
        @java.lang.Override
        public DataServiceFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new DataServiceFutureStub(channel, callOptions);
        }
      };
    return DataServiceFutureStub.newStub(factory, channel);
  }

  /**
   * <pre>
   * 数据采集服务定义
   * </pre>
   */
  public interface AsyncService {

    /**
     * <pre>
     * 单条数据采集
     * </pre>
     */
    default void collect(com.omnitrust.collector.grpc.CollectRequest request,
        io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getCollectMethod(), responseObserver);
    }

    /**
     * <pre>
     * 批量数据采集（流式）
     * </pre>
     */
    default io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectRequest> collectStream(
        io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse> responseObserver) {
      return io.grpc.stub.ServerCalls.asyncUnimplementedStreamingCall(getCollectStreamMethod(), responseObserver);
    }

    /**
     * <pre>
     * 双向流式数据采集
     * </pre>
     */
    default io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectRequest> collectBidirectionalStream(
        io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse> responseObserver) {
      return io.grpc.stub.ServerCalls.asyncUnimplementedStreamingCall(getCollectBidirectionalStreamMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service DataService.
   * <pre>
   * 数据采集服务定义
   * </pre>
   */
  public static abstract class DataServiceImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return DataServiceGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service DataService.
   * <pre>
   * 数据采集服务定义
   * </pre>
   */
  public static final class DataServiceStub
      extends io.grpc.stub.AbstractAsyncStub<DataServiceStub> {
    private DataServiceStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected DataServiceStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new DataServiceStub(channel, callOptions);
    }

    /**
     * <pre>
     * 单条数据采集
     * </pre>
     */
    public void collect(com.omnitrust.collector.grpc.CollectRequest request,
        io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getCollectMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     * <pre>
     * 批量数据采集（流式）
     * </pre>
     */
    public io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectRequest> collectStream(
        io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse> responseObserver) {
      return io.grpc.stub.ClientCalls.asyncClientStreamingCall(
          getChannel().newCall(getCollectStreamMethod(), getCallOptions()), responseObserver);
    }

    /**
     * <pre>
     * 双向流式数据采集
     * </pre>
     */
    public io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectRequest> collectBidirectionalStream(
        io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse> responseObserver) {
      return io.grpc.stub.ClientCalls.asyncBidiStreamingCall(
          getChannel().newCall(getCollectBidirectionalStreamMethod(), getCallOptions()), responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service DataService.
   * <pre>
   * 数据采集服务定义
   * </pre>
   */
  public static final class DataServiceBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<DataServiceBlockingStub> {
    private DataServiceBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected DataServiceBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new DataServiceBlockingStub(channel, callOptions);
    }

    /**
     * <pre>
     * 单条数据采集
     * </pre>
     */
    public com.omnitrust.collector.grpc.CollectResponse collect(com.omnitrust.collector.grpc.CollectRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getCollectMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service DataService.
   * <pre>
   * 数据采集服务定义
   * </pre>
   */
  public static final class DataServiceFutureStub
      extends io.grpc.stub.AbstractFutureStub<DataServiceFutureStub> {
    private DataServiceFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected DataServiceFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new DataServiceFutureStub(channel, callOptions);
    }

    /**
     * <pre>
     * 单条数据采集
     * </pre>
     */
    public com.google.common.util.concurrent.ListenableFuture<com.omnitrust.collector.grpc.CollectResponse> collect(
        com.omnitrust.collector.grpc.CollectRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getCollectMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_COLLECT = 0;
  private static final int METHODID_COLLECT_STREAM = 1;
  private static final int METHODID_COLLECT_BIDIRECTIONAL_STREAM = 2;

  private static final class MethodHandlers<Req, Resp> implements
      io.grpc.stub.ServerCalls.UnaryMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ServerStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ClientStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.BidiStreamingMethod<Req, Resp> {
    private final AsyncService serviceImpl;
    private final int methodId;

    MethodHandlers(AsyncService serviceImpl, int methodId) {
      this.serviceImpl = serviceImpl;
      this.methodId = methodId;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public void invoke(Req request, io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_COLLECT:
          serviceImpl.collect((com.omnitrust.collector.grpc.CollectRequest) request,
              (io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse>) responseObserver);
          break;
        default:
          throw new AssertionError();
      }
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public io.grpc.stub.StreamObserver<Req> invoke(
        io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_COLLECT_STREAM:
          return (io.grpc.stub.StreamObserver<Req>) serviceImpl.collectStream(
              (io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse>) responseObserver);
        case METHODID_COLLECT_BIDIRECTIONAL_STREAM:
          return (io.grpc.stub.StreamObserver<Req>) serviceImpl.collectBidirectionalStream(
              (io.grpc.stub.StreamObserver<com.omnitrust.collector.grpc.CollectResponse>) responseObserver);
        default:
          throw new AssertionError();
      }
    }
  }

  public static final io.grpc.ServerServiceDefinition bindService(AsyncService service) {
    return io.grpc.ServerServiceDefinition.builder(getServiceDescriptor())
        .addMethod(
          getCollectMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              com.omnitrust.collector.grpc.CollectRequest,
              com.omnitrust.collector.grpc.CollectResponse>(
                service, METHODID_COLLECT)))
        .addMethod(
          getCollectStreamMethod(),
          io.grpc.stub.ServerCalls.asyncClientStreamingCall(
            new MethodHandlers<
              com.omnitrust.collector.grpc.CollectRequest,
              com.omnitrust.collector.grpc.CollectResponse>(
                service, METHODID_COLLECT_STREAM)))
        .addMethod(
          getCollectBidirectionalStreamMethod(),
          io.grpc.stub.ServerCalls.asyncBidiStreamingCall(
            new MethodHandlers<
              com.omnitrust.collector.grpc.CollectRequest,
              com.omnitrust.collector.grpc.CollectResponse>(
                service, METHODID_COLLECT_BIDIRECTIONAL_STREAM)))
        .build();
  }

  private static abstract class DataServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    DataServiceBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return com.omnitrust.collector.grpc.DataServiceProto.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("DataService");
    }
  }

  private static final class DataServiceFileDescriptorSupplier
      extends DataServiceBaseDescriptorSupplier {
    DataServiceFileDescriptorSupplier() {}
  }

  private static final class DataServiceMethodDescriptorSupplier
      extends DataServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    DataServiceMethodDescriptorSupplier(java.lang.String methodName) {
      this.methodName = methodName;
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.MethodDescriptor getMethodDescriptor() {
      return getServiceDescriptor().findMethodByName(methodName);
    }
  }

  private static volatile io.grpc.ServiceDescriptor serviceDescriptor;

  public static io.grpc.ServiceDescriptor getServiceDescriptor() {
    io.grpc.ServiceDescriptor result = serviceDescriptor;
    if (result == null) {
      synchronized (DataServiceGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new DataServiceFileDescriptorSupplier())
              .addMethod(getCollectMethod())
              .addMethod(getCollectStreamMethod())
              .addMethod(getCollectBidirectionalStreamMethod())
              .build();
        }
      }
    }
    return result;
  }
}
